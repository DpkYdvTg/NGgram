/*
 * This file is a part of NGgram, a fork of Telegram X
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.dpkydv.nggram.chats;

import android.content.Context;
import android.view.View;

import androidx.annotation.Nullable;

import com.dpkydv.nggram.appearance.NggramExpressive;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.DoubleTextWrapper;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.ui.ContactsController;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.RecyclerViewController;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.util.SenderPickerDelegate;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import tgx.td.ChatId;
import tgx.td.Td;

/**
 * A community's lists, one page for each: your chats that can be added, the chats others asked to add, the
 * administrators and the removed users. The rows are chat rows, so both designs draw them (TgxPagesBatch1).
 */
public final class NggramCommunityListController extends RecyclerViewController<NggramCommunityListController.Args> implements View.OnClickListener, SenderPickerDelegate, TdlibCache.CommunityDataChangeListener {
  public static final int MODE_ADD_CHAT = 0, MODE_REQUESTS = 1, MODE_ADMINS = 2, MODE_REMOVED = 3;

  /** Read one page after another (the Compose list has no scroll of this page's RecyclerView), up to a sane number. */
  private static final int PAGE_SIZE = 100, MAX_ROWS = 1000;

  public static final class Args {
    public final long communityId;
    public final int mode;

    public Args (long communityId, int mode) {
      this.communityId = communityId;
      this.mode = mode;
    }
  }

  public static void open (ViewController<?> context, long communityId, int mode) {
    if (communityId != 0) {
      NggramCommunityListController c = new NggramCommunityListController(context.context(), context.tdlib());
      c.setArguments(new Args(communityId, mode));
      context.navigateTo(c);
    }
  }

  public NggramCommunityListController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  /** One row: a chat or a person, and what TDLib said about it. */
  private static final class Row {
    final long chatId;
    @Nullable final TdApi.MessageSender senderId;
    final CharSequence subtitle;
    @Nullable final TdApi.Object source;

    Row (long chatId, @Nullable TdApi.MessageSender senderId, CharSequence subtitle, @Nullable TdApi.Object source) {
      this.chatId = chatId;
      this.senderId = senderId;
      this.subtitle = subtitle;
      this.source = source;
    }
  }

  private SettingsAdapter adapter;
  /** null while the first answer is on its way. */
  @Nullable private List<Row> rows;
  private int totalCount;
  /** The next page: an offset string (requests) or the rows already read (removed users); no more when done. */
  private String nextOffset = "";
  private int loadedCount;
  private boolean loading, endReached;
  /** Raised by every fresh read, so an older answer that comes late is dropped. */
  private int generation;
  @Nullable private TdApi.MessageSender picked;

  private long communityId () {
    return getArgumentsStrict().communityId;
  }

  private int mode () {
    return getArgumentsStrict().mode;
  }

  @Override
  public int getId () {
    return R.id.controller_nggramCommunityList;
  }

  @Override
  public CharSequence getName () {
    switch (mode()) {
      case MODE_REQUESTS:
        return Lang.getString(R.string.NggramCommunityRequests);
      case MODE_ADMINS:
        return Lang.getString(R.string.NggramCommunityAdmins);
      case MODE_REMOVED:
        return Lang.getString(R.string.NggramCommunityRemoved);
    }
    return Lang.getString(R.string.NggramCommunityAddChat);
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return rows == null;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        view.setIconColorId(item.getId() == R.id.btn_nggramCommunityDeclineAll ? ColorId.textNegative : ColorId.icon);
      }
    };
    recyclerView.setAdapter(adapter);
    tdlib.cache().subscribeToCommunityUpdates(communityId(), this);
    buildItems();
    load();
  }

  @Override
  public void destroy () {
    super.destroy();
    tdlib.cache().unsubscribeFromCommunityUpdates(communityId(), this);
  }

  // Loading

  /** Reads the list from the start; the rows on screen stay until the answer is here. */
  private void load () {
    generation++;
    nextOffset = "";
    loadedCount = 0;
    endReached = false;
    loading = false;
    request(new ArrayList<>());
  }

  private void loadMore () {
    if (!loading && !endReached && rows != null && rows.size() < MAX_ROWS) {
      request(new ArrayList<>(rows));
    }
  }

  private void request (List<Row> into) {
    loading = true;
    final int expected = generation;
    switch (mode()) {
      case MODE_ADD_CHAT:
        tdlib.send(new TdApi.GetSuitableCommunityChats(), (chats, error) -> runOnUiThreadOptional(() -> {
          if (expected != generation) {
            return;
          }
          if (chats != null) {
            for (long chatId : chats.chatIds) {
              if (tdlib.chat(chatId) != null && NggramCommunities.communityOf(tdlib, chatId) != communityId()) {
                into.add(new Row(chatId, null, NggramCommunityController.subtitleFor(tdlib, tdlib.chatStrict(chatId)), null));
              }
            }
          }
          onLoaded(into, into.size(), true, error);
        }));
        break;
      case MODE_REQUESTS:
        tdlib.send(new TdApi.GetCommunityAddChatRequests(communityId(), nextOffset, PAGE_SIZE), (result, error) -> runOnUiThreadOptional(() -> {
          if (expected != generation) {
            return;
          }
          if (result != null) {
            nextOffset = result.nextOffset;
            for (TdApi.CommunityAddChatRequest request : result.requests) {
              CharSequence subtitle = Lang.getString(request.isHidden ? R.string.NggramCommunitySuggestedByHidden : R.string.NggramCommunitySuggestedBy, tdlib.cache().userName(request.senderUserId));
              into.add(new Row(request.chatId, null, subtitle, request));
            }
          }
          onLoaded(into, result != null ? Math.max(result.totalCount, into.size()) : into.size(), result == null || result.requests.length == 0 || result.nextOffset.isEmpty(), error);
        }));
        break;
      case MODE_ADMINS:
        tdlib.send(new TdApi.GetCommunityAdministrators(communityId()), (result, error) -> runOnUiThreadOptional(() -> {
          if (expected != generation) {
            return;
          }
          if (result != null) {
            for (TdApi.CommunityAdministrator admin : result.administrators) {
              into.add(new Row(0, new TdApi.MessageSenderUser(admin.userId), adminSubtitle(admin.status), admin));
            }
          }
          onLoaded(into, into.size(), true, error);
        }));
        break;
      case MODE_REMOVED:
        tdlib.send(new TdApi.GetCommunityBannedMembers(communityId(), "", loadedCount, PAGE_SIZE), (result, error) -> runOnUiThreadOptional(() -> {
          if (expected != generation) {
            return;
          }
          if (result != null) {
            loadedCount += result.members.length;
            for (TdApi.CommunityBannedMember member : result.members) {
              CharSequence subtitle = member.bannedByUserId != 0 ? Lang.getString(R.string.NggramCommunityRemovedBy, tdlib.cache().userName(member.bannedByUserId)) : "";
              into.add(new Row(0, member.memberId, subtitle, member));
            }
          }
          onLoaded(into, result != null ? Math.max(result.totalCount, into.size()) : into.size(), result == null || result.members.length == 0 || loadedCount >= result.totalCount, error);
        }));
        break;
    }
  }

  private static CharSequence adminSubtitle (TdApi.CommunityMemberStatus status) {
    return Lang.getString(status.getConstructor() == TdApi.CommunityMemberStatusCreator.CONSTRUCTOR ? R.string.NggramCommunityOwner : R.string.NggramCommunityAdmin);
  }

  private void onLoaded (List<Row> loaded, int count, boolean isEnd, @Nullable TdApi.Error error) {
    loading = false;
    endReached = isEnd;
    if (error != null) {
      NggramCommunityManage.showError(error);
      if (rows != null) {
        return; // what was there stays
      }
    }
    rows = loaded;
    totalCount = count;
    buildItems();
    executeScheduledAnimation();
    if (error == null) {
      loadMore();
    }
  }

  // A change of the community (a chat was added, someone was promoted elsewhere): its lists are read again

  @Override
  public void onCommunityUpdated (TdApi.Community community) { }

  @Override
  public void onCommunityFullUpdated (long id, TdApi.CommunityFullInfo full) {
    runOnUiThreadOptional(() -> {
      if (rows != null && !loading) {
        load();
      }
    });
  }

  // Rows

  private void buildItems () {
    final List<ListItem> items = new ArrayList<>();
    if (rows == null) {
      items.add(NggramExpressive.isEnabled() ? new ListItem(ListItem.TYPE_PROGRESS) : new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramCommunityLoading));
      adapter.setItems(items, false);
      return;
    }
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));

    // What can be done with the whole list
    if (mode() == MODE_ADMINS && NggramCommunityManage.canPromote(tdlib, communityId())) {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramCommunityAddAdmin, R.drawable.baseline_person_add_24, R.string.NggramCommunityAddAdmin));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    } else if (mode() == MODE_REQUESTS && rows.size() > 1 && NggramCommunityManage.canHandleRequests(tdlib, communityId())) {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramCommunityAcceptAll, R.drawable.baseline_done_all_24, R.string.NggramCommunityAcceptAll));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramCommunityDeclineAll, R.drawable.baseline_close_24, R.string.NggramCommunityDeclineAll).setTextColorId(ColorId.textNegative));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }

    final List<ListItem> list = new ArrayList<>();
    final Set<Long> present = new HashSet<>();
    for (int i = 0; i < rows.size(); i++) {
      Row row = rows.get(i);
      DoubleTextWrapper wrapper = wrapperOf(row);
      if (wrapper == null || !present.add(row.senderId != null ? Td.getSenderId(row.senderId) : row.chatId)) {
        continue;
      }
      wrapper.setForcedSubtitle(row.subtitle);
      if (!list.isEmpty()) {
        list.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      }
      ListItem item = new ListItem(ListItem.TYPE_CHAT_SMALL, R.id.btn_nggramCommunityRow).setData(wrapper).setLongId(i);
      if (NggramExpressive.isEnabled()) {
        item.setStringValue(row.subtitle); // the Compose row's supporting text (TgxChatRowsHints)
      }
      list.add(item);
    }
    if (!list.isEmpty()) {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.addAll(list);
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, hint(list.isEmpty())));
    adapter.setItems(items, false);
  }

  private int hint (boolean empty) {
    switch (mode()) {
      case MODE_REQUESTS:
        return empty ? R.string.NggramCommunityRequestsEmpty : R.string.NggramCommunityRequestsInfo;
      case MODE_ADMINS:
        return R.string.NggramCommunityAdminsInfo;
      case MODE_REMOVED:
        return empty ? R.string.NggramCommunityRemovedEmpty : R.string.NggramCommunityRemovedInfo;
    }
    return empty ? R.string.NggramCommunityAddEmpty : R.string.NggramCommunityAddListInfo;
  }

  /** null for a chat TDLib doesn't know: it can't be shown or opened. */
  @Nullable
  private DoubleTextWrapper wrapperOf (Row row) {
    if (row.senderId != null && row.senderId.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR) {
      return new DoubleTextWrapper(tdlib, ((TdApi.MessageSenderUser) row.senderId).userId, false);
    }
    TdApi.Chat chat = tdlib.chat(row.senderId != null ? Td.getSenderId(row.senderId) : row.chatId);
    return chat != null ? new DoubleTextWrapper(tdlib, chat, true, false) : null;
  }

  // Taps

  @Override
  public void onClick (View v) {
    final int id = v.getId();
    if (id == R.id.btn_nggramCommunityAddAdmin) {
      pickAdmin();
    } else if (id == R.id.btn_nggramCommunityAcceptAll) {
      decideAll(true);
    } else if (id == R.id.btn_nggramCommunityDeclineAll) {
      decideAll(false);
    } else if (id == R.id.btn_nggramCommunityRow && v.getTag() instanceof ListItem && rows != null) {
      final int index = (int) ((ListItem) v.getTag()).getLongId();
      if (index >= 0 && index < rows.size()) {
        onRowClick(rows.get(index));
      }
    }
  }

  private void onRowClick (Row row) {
    switch (mode()) {
      case MODE_ADD_CHAT:
        NggramCommunityManage.askAndAdd(this, communityId(), row.chatId, () -> {
          if (!isDestroyed()) {
            navigateBack();
          }
        });
        break;
      case MODE_REQUESTS:
        showRequest(row);
        break;
      case MODE_ADMINS:
        openAdmin((TdApi.CommunityAdministrator) row.source);
        break;
      case MODE_REMOVED:
        showRemoved(row);
        break;
    }
  }

  // Requests

  private void showRequest (Row row) {
    final boolean canDecide = NggramCommunityManage.canHandleRequests(tdlib, communityId());
    final int open = tdlib.isChannel(row.chatId) ? R.string.NggramCommunityViewChannel : ChatId.isPrivate(row.chatId) ? R.string.NggramCommunityViewBot : R.string.NggramCommunityViewGroup;
    final String title = tdlib.chatTitle(row.chatId);
    if (!canDecide) { // your own request, still waiting
      tdlib.ui().openChat(this, row.chatId, new TdlibUi.ChatOpenParameters().keepStack());
      return;
    }
    showOptions(title,
      new int[] {R.id.btn_nggramCommunityAccept, R.id.btn_nggramCommunityDecline, R.id.btn_nggramCommunityChat},
      new String[] {Lang.getString(R.string.NggramCommunityAdd), Lang.getString(R.string.NggramCommunityDecline), Lang.getString(open)},
      new int[] {OptionColor.NORMAL, OptionColor.RED, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_check_24, R.drawable.baseline_close_24, R.drawable.baseline_visibility_24},
      (itemView, id) -> {
        if (id == R.id.btn_nggramCommunityAccept || id == R.id.btn_nggramCommunityDecline) {
          decide(row, id == R.id.btn_nggramCommunityAccept);
        } else if (id == R.id.btn_nggramCommunityChat) {
          tdlib.ui().openChat(this, row.chatId, new TdlibUi.ChatOpenParameters().keepStack());
        }
        return true;
      });
  }

  private void decide (Row row, boolean approve) {
    final long communityId = communityId();
    tdlib.send(new TdApi.ProcessCommunityAddChatRequest(communityId, row.chatId, approve), (ok, error) -> {
      if (error != null) {
        NggramCommunityManage.showError(error);
        return;
      }
      if (approve) {
        NggramCommunities.confirm(tdlib, row.chatId, communityId);
      }
      NggramCommunityManage.toast(approve ? R.string.NggramCommunityChatAdded : R.string.NggramCommunityDeclined);
      onDecided();
    });
  }

  private void decideAll (boolean approve) {
    final long communityId = communityId();
    final CharSequence info = Lang.getStringBold(approve ? R.string.NggramCommunityAcceptAllConfirm : R.string.NggramCommunityDeclineAllConfirm, String.valueOf(totalCount));
    showConfirm(info, Lang.getString(approve ? R.string.NggramCommunityAcceptAll : R.string.NggramCommunityDeclineAll), approve ? R.drawable.baseline_done_all_24 : R.drawable.baseline_close_24, approve ? OptionColor.NORMAL : OptionColor.RED, () ->
      tdlib.send(new TdApi.ProcessCommunityAddChatRequests(communityId, approve), (ok, error) -> {
        if (error != null) {
          NggramCommunityManage.showError(error);
        }
        onDecided(); // with an error, some of them may have been handled
      })
    );
  }

  /** Any thread: the list and the community's counts are read again. */
  private void onDecided () {
    NggramCommunityManage.reload(tdlib, communityId());
    runOnUiThreadOptional(this::load);
  }

  // Administrators

  private void openAdmin (TdApi.CommunityAdministrator admin) {
    final boolean canEdit = admin.status.getConstructor() == TdApi.CommunityMemberStatusAdministrator.CONSTRUCTOR && ((TdApi.CommunityMemberStatusAdministrator) admin.status).canBeEdited;
    if (canEdit) {
      openRights(admin.userId, ((TdApi.CommunityMemberStatusAdministrator) admin.status).rights);
    } else {
      tdlib.ui().openPrivateProfile(this, admin.userId, null);
    }
  }

  private void openRights (long userId, @Nullable TdApi.CommunityAdministratorRights rights) {
    NggramCommunityAdminController c = new NggramCommunityAdminController(context, tdlib);
    c.setArguments(new NggramCommunityAdminController.Args(communityId(), userId, rights, this::load));
    navigateTo(c);
  }

  private void pickAdmin () {
    ContactsController c = new ContactsController(context, tdlib);
    c.setArguments(new ContactsController.Args(this));
    navigateTo(c);
  }

  @Override
  public boolean allowGlobalSearch () {
    return true;
  }

  @Override
  public String getUserPickTitle () {
    return Lang.getString(R.string.NggramCommunityAddAdmin);
  }

  @Override
  public boolean onSenderPick (ContactsController context, View view, TdApi.MessageSender senderId) {
    if (senderId.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR) {
      picked = senderId;
      context.navigateBack(); // to this page, which opens the rights (a person found by search doesn't go back by itself)
    }
    return false;
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (picked != null) {
      final long userId = Td.getSenderUserId(picked);
      picked = null;
      if (rows != null) {
        for (Row row : rows) {
          if (row.source instanceof TdApi.CommunityAdministrator && ((TdApi.CommunityAdministrator) row.source).userId == userId) {
            openAdmin((TdApi.CommunityAdministrator) row.source); // already one: their rights
            return;
          }
        }
      }
      openRights(userId, null);
    }
  }

  // Removed users

  private void showRemoved (Row row) {
    final TdApi.MessageSender senderId = row.senderId;
    if (senderId == null) {
      return;
    }
    final boolean isUser = senderId.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR;
    showOptions(tdlib.senderName(senderId),
      new int[] {R.id.btn_nggramCommunityUnban, R.id.btn_openChat},
      new String[] {Lang.getString(R.string.NggramCommunityUnban), Lang.getString(isUser ? R.string.NggramCommunityViewProfile : R.string.NggramCommunityViewChannel)},
      new int[] {OptionColor.NORMAL, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_undo_24, isUser ? R.drawable.baseline_person_24 : R.drawable.baseline_visibility_24},
      (itemView, id) -> {
        if (id == R.id.btn_nggramCommunityUnban) {
          NggramCommunityManage.setBanned(tdlib, communityId(), senderId, false, () -> {
            if (!isDestroyed()) {
              load();
            }
          });
        } else if (id == R.id.btn_openChat) {
          if (isUser) {
            tdlib.ui().openPrivateProfile(this, Td.getSenderUserId(senderId), null);
          } else {
            tdlib.ui().openChat(this, Td.getSenderId(senderId), new TdlibUi.ChatOpenParameters().keepStack());
          }
        }
        return true;
      });
  }
}
