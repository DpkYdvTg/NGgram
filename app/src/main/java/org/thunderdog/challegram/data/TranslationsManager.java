package org.thunderdog.challegram.data;

import androidx.annotation.Nullable;

import com.dpkydv.nggram.translate.NggramTranslator;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.util.TranslationCounterDrawable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import me.vkryl.core.StringUtils;
import tgx.td.Td;
import tgx.td.TdConstants;

public final class TranslationsManager {

  private final Tdlib tdlib;
  private final Translatable message;
  private final OnChangeTranslatedStatus statusDelegate;
  private final OnChangeTranslatedResult resultDelegate;
  private final OnNewTranslatedError errorDelegate;
  private String currentTranslatedLanguage;
  private String lastTranslatedLanguage;

  public interface OnNewTranslatedError {
    void onError (String string);
  }

  public interface OnChangeTranslatedStatus {
    void setTranslatedStatus (int status, boolean animated);
  }

  public interface OnChangeTranslatedResult {
    void setTranslationResult (TdApi.FormattedText translationResult);
  }

  public interface Translatable {
    @Nullable
    String getOriginalMessageLanguage ();

    TdApi.FormattedText getTextToTranslate ();

    /**
     * NGgram: the chat the text is from, 0 if there is none (e.g. a bio), {@code NggramTranslator.CHAT_UNKNOWN} if it can't
     * be told. Third-party translation services are never used in secret chats or for an unknown chat.
     */
    default long nggramChatId () {
      return 0;
    }
  }

  public TranslationsManager (Tdlib tdlib, Translatable message, OnChangeTranslatedStatus statusDelegate, OnChangeTranslatedResult resultDelegate, OnNewTranslatedError errorDelegate) {
    this.tdlib = tdlib;
    this.message = message;
    this.statusDelegate = statusDelegate;
    this.resultDelegate = resultDelegate;
    this.errorDelegate = errorDelegate;
  }

  public void stopTranslation () {
    requestTranslation(null);
  }

  private int lastDispatchedStatus = TranslationCounterDrawable.TRANSLATE_STATUS_DEFAULT;
  private TdApi.FormattedText lastDispatchedResult;

  private void dispatchStatus (int status, boolean animated) {
    if (lastDispatchedStatus != status) {
      this.lastDispatchedStatus = status;
      statusDelegate.setTranslatedStatus(status, animated);
    }
  }

  private void dispatchResult (int status, @Nullable TdApi.FormattedText result, boolean animated) {
    dispatchStatus(status, animated);
    if (!Td.equalsTo(lastDispatchedResult, result)) {
      this.lastDispatchedResult = result;
      resultDelegate.setTranslationResult(result);
    }
  }

  /** NGgram: how an auto-translate request ended. Its errors go here instead of each message's own tooltip. */
  public interface NggramListener {
    /**
     * @param error null when the translation is shown (or there was nothing to translate), otherwise as received
     * @param errorText the error as shown to the user, null with {@code error}
     * @param notice why the chosen service failed when Telegram translated instead, otherwise null
     * @param sent whether a request was sent; false when answered from a cache or there was nothing to translate
     */
    void onDone (@Nullable TdApi.Error error, @Nullable String errorText, @Nullable String notice, boolean sent);
  }

  /** NGgram: translations shared by every message and screen, so a chat opened again isn't translated again. */
  private static final android.util.LruCache<String, Object[]> nggramSharedCache = new android.util.LruCache<>(400);

  public void requestTranslation (String language) {
    requestTranslation(language, false, null);
  }

  /**
   * NGgram: auto-translate; {@code listener} is told when the request ends, whatever the outcome. A translation Telegram
   * made after the chosen service failed is used too, and {@code telegramOnly} asks Telegram, not the chosen service.
   */
  public void nggramRequestTranslation (String language, boolean telegramOnly, NggramListener listener) {
    requestTranslation(language, telegramOnly, listener);
  }

  /** NGgram: whether {@link #nggramRequestTranslation} would be answered without sending a request. */
  public boolean nggramIsAnsweredLocally (String language) {
    if (language == null || StringUtils.equalsOrBothEmpty(language, message.getOriginalMessageLanguage())) {
      return true;
    }
    TdApi.FormattedText textToTranslate = prepareTextToTranslate(message.getTextToTranslate());
    return textToTranslate == null || nggramFindCached(textToTranslate.text, language, nggramCacheKeys(language, true)) != null;
  }

  private void requestTranslation (String language, boolean telegramOnly, @Nullable NggramListener listener) {
    currentTranslatedLanguage = language;
    if (language == null || StringUtils.equalsOrBothEmpty(language, message.getOriginalMessageLanguage())) {
      dispatchResult(TranslationCounterDrawable.TRANSLATE_STATUS_DEFAULT, null, true);
      currentTranslatedLanguage = null;
      if (listener != null) {
        listener.onDone(null, null, null, false);
      }
      return;
    }

    if (currentTranslatedLanguage != null) {
      lastTranslatedLanguage = currentTranslatedLanguage;
    }

    TdApi.FormattedText original = message.getTextToTranslate();
    TdApi.FormattedText textToTranslate = prepareTextToTranslate(original);
    if (textToTranslate == null) {
      if (listener != null) {
        listener.onDone(null, null, null, false);
      }
      return;
    }

    // NGgram: cached per translation service, so choosing another service translates again
    TdApi.FormattedText cachedText = nggramFindCached(textToTranslate.text, language, nggramCacheKeys(language, listener != null));
    if (cachedText != null) {
      nggramTranslatedBy = nggramFoundProvider;
      dispatchResult(TranslationCounterDrawable.TRANSLATE_STATUS_SUCCESS, cachedText, true);
      if (listener != null) {
        listener.onDone(null, null, null, false);
      }
      return;
    }

    if (hashtagsOf(original).containsAll(wordsOf(original.text))) {
      // only hashtags: nothing to translate (NGgram: no cache entry, its cache is per service)
      dispatchResult(TranslationCounterDrawable.TRANSLATE_STATUS_SUCCESS, original, true);
      if (listener != null) {
        listener.onDone(null, null, null, false);
      }
      return;
    }

    dispatchStatus(TranslationCounterDrawable.TRANSLATE_STATUS_LOADING, true);
    tdlib.ui().post(() -> requestTranslationImpl(textToTranslate, language, telegramOnly, (object, provider, providerError) -> tdlib.ui().post(() -> {
      // NGgram: a message edited while this was on its way: the answer is for the old text
      TdApi.FormattedText currentText = message.getTextToTranslate();
      boolean edited = message instanceof TGMessage && (currentText == null || !StringUtils.equalsOrBothEmpty(currentText.text, textToTranslate.text));
      boolean current = StringUtils.equalsOrBothEmpty(currentTranslatedLanguage, language) && !edited;
      if (object instanceof TdApi.FormattedText) {
        TdApi.FormattedText text = prepareTranslatedText(original, (TdApi.FormattedText) object);
        // under the key of the service that actually translated: after a fallback to Telegram the chosen service is tried again next time
        saveCachedTextTranslation(textToTranslate.text, language, provider + ":" + language, text, provider);
        nggramSharedCache.put(provider + ":" + language + "\u0001" + textToTranslate.text, new Object[] {text, provider});
        if (current) {
          if (providerError != null && listener == null) {
            errorDelegate.onError(providerError);
          }
          nggramTranslatedBy = provider;
          dispatchResult(TranslationCounterDrawable.TRANSLATE_STATUS_SUCCESS, text, true);
        }
        if (listener != null) {
          listener.onDone(null, null, providerError, true);
        }
      } else {
        if (current) {
          dispatchStatus(TranslationCounterDrawable.TRANSLATE_STATUS_ERROR, true);
          if (object instanceof TdApi.Error && listener == null) {
            // a third-party service's error already reads "Google Translate: ..."
            errorDelegate.onError(NggramTranslator.isThirdParty(provider) ? ((TdApi.Error) object).message : TD.toErrorString(object));
          }
        }
        if (listener != null) {
          TdApi.Error error = object instanceof TdApi.Error ? (TdApi.Error) object : new TdApi.Error(500, TD.toErrorString(object));
          listener.onDone(error, NggramTranslator.isThirdParty(provider) ? error.message : TD.toErrorString(error), null, true);
        }
      }
    })));
  }

  private int nggramTranslatedBy = -1, nggramFoundProvider = -1;

  /** NGgram: the service that made the translation shown last ({@code NggramTranslator.PROVIDER_*}), or -1. */
  public int getTranslatedBy () {
    return nggramTranslatedBy;
  }

  /**
   * NGgram: the keys a translation is looked up under, the chosen service's first. Auto-translate also takes what
   * Telegram made after the chosen service failed, so a chat opened again sends nothing.
   */
  private String[] nggramCacheKeys (String language, boolean auto) {
    int provider = NggramTranslator.providerFor(message.nggramChatId());
    String key = provider + ":" + language;
    return auto && NggramTranslator.isThirdParty(provider) ? new String[] {key, NggramTranslator.PROVIDER_TELEGRAM + ":" + language} : new String[] {key};
  }

  /** NGgram: this message's translation, or another message's with the same text (then saved as this message's). */
  private @Nullable TdApi.FormattedText nggramFindCached (String text, String language, String[] keys) {
    for (String key : keys) {
      TdApi.FormattedText cached = getCachedTranslation(text, key);
      int provider;
      if (cached != null) {
        provider = getCachedTranslationProvider(text, key);
      } else {
        Object[] shared = nggramSharedCache.get(key + "\u0001" + text);
        if (shared == null) {
          continue;
        }
        cached = (TdApi.FormattedText) shared[0];
        provider = (Integer) shared[1];
      }
      // also the latest under the language, which is what is shown (e.g. for Copy)
      saveCachedTextTranslation(text, language, key, cached, provider);
      nggramFoundProvider = provider;
      return cached;
    }
    return null;
  }

  public String getCurrentTranslatedLanguage () {
    return currentTranslatedLanguage;
  }

  public String getLastTranslatedLanguage () {
    return lastTranslatedLanguage;
  }

  private void requestTranslationImpl (TdApi.FormattedText originalText, String toLanguage, boolean telegramOnly, NggramTranslator.Callback callback) {
    // NGgram: Telegram, or the third-party service chosen in Settings, NGgram, Chats, Translation (an unknown chat stays on Telegram)
    NggramTranslator.translate(tdlib, originalText, message.getOriginalMessageLanguage(), toLanguage, telegramOnly ? NggramTranslator.CHAT_UNKNOWN : message.nggramChatId(), callback);
  }




  private final HashMap<String, TranslatedCachedValue> mTranslationsCache2 = new HashMap<>();

  private static class TranslatedCachedValue {
    public String originalLanguage;
    public final HashMap<String, TdApi.FormattedText> translationsCache;
    /** NGgram: which service made each translation. */
    public final HashMap<String, Integer> translatedBy = new HashMap<>();

    public TranslatedCachedValue (String originalLanguage) {
      this.originalLanguage = originalLanguage;
      this.translationsCache = new HashMap<>();
    }
  }

  public @Nullable String getCachedTextLanguage (String text) {
    TranslatedCachedValue cachedValue = mTranslationsCache2.get(text);
    return (cachedValue != null ? cachedValue.originalLanguage : null);
  }

  public void saveCachedTextLanguage (String text, String language) {
    TranslatedCachedValue cachedValue = mTranslationsCache2.get(text);
    if (cachedValue == null) {
      mTranslationsCache2.put(text, new TranslatedCachedValue(language));
    } else if (cachedValue.originalLanguage == null) {
      cachedValue.originalLanguage = language; // NGgram: an entry made by a translation before the language was known
    }
  }

  /** The latest translation to {@code language}, whichever service made it (what is shown, e.g. for Copy). */
  public @Nullable TdApi.FormattedText getCachedTextTranslation (String text, String language) {
    return getCachedTranslation(text, language);
  }

  private @Nullable TdApi.FormattedText getCachedTranslation (String text, String key) {
    TranslatedCachedValue cachedValue = mTranslationsCache2.get(text);
    return (cachedValue != null ? cachedValue.translationsCache.get(key) : null);
  }

  private int getCachedTranslationProvider (String text, String key) {
    TranslatedCachedValue cachedValue = mTranslationsCache2.get(text);
    Integer provider = cachedValue != null ? cachedValue.translatedBy.get(key) : null;
    return provider != null ? provider : -1;
  }

  /** Saved under the language (the latest) and under the service's own key {@code providerKey}. */
  private void saveCachedTextTranslation (String text, String language, String providerKey, TdApi.FormattedText translated, int provider) {
    TranslatedCachedValue cachedValue = mTranslationsCache2.get(text);
    if (cachedValue == null) {
      // NGgram: also cached when the language wasn't detected, so toggling Translate doesn't send a new request
      cachedValue = new TranslatedCachedValue(null);
      mTranslationsCache2.put(text, cachedValue);
    }
    cachedValue.translationsCache.put(language, translated);
    cachedValue.translationsCache.put(providerKey, translated);
    cachedValue.translatedBy.put(language, provider);
    cachedValue.translatedBy.put(providerKey, provider);
  }



  public static TdApi.FormattedText prepareTextToTranslate (TdApi.FormattedText text) {
    if (text == null || text.entities == null || text.entities.length == 0) {
      return text;
    }
    try {
      TdApi.TextEntity[] entities = new TdApi.TextEntity[text.entities.length];
      for (int a = 0; a < entities.length; a++) {
        TdApi.TextEntity entity = text.entities[a];
        if (entity.type instanceof TdApi.TextEntityTypeUrl) {
          String url = text.text.substring(entity.offset, entity.offset + entity.length);
          TdApi.TextEntityType newEntityTypeUrl = new TdApi.TextEntityTypeTextUrl(url);
          entities[a] = new TdApi.TextEntity(entity.offset, entity.length, newEntityTypeUrl);
        } else if (entity.type instanceof TdApi.TextEntityTypeMention) {
          String username = text.text.substring(entity.offset + 1, entity.offset + entity.length);
          TdApi.TextEntityType newEntityTypeUrl = new TdApi.TextEntityTypeTextUrl("https://t.me/" + username);
          entities[a] = new TdApi.TextEntity(entity.offset, entity.length, newEntityTypeUrl);
        }  else if (entity.type instanceof TdApi.TextEntityTypeHashtag) {
          TdApi.TextEntityType newEntityTypeUrl = new TdApi.TextEntityTypeCode();
          entities[a] = new TdApi.TextEntity(entity.offset, entity.length, newEntityTypeUrl);
        } else {
          entities[a] = entity;
        }
      }

      return new TdApi.FormattedText(text.text, entities);
    } catch (Exception e) {
      return text;
    }
  }

  public static TdApi.FormattedText prepareTranslatedText (
    TdApi.FormattedText original,
    TdApi.FormattedText text
  ) {
    // The server sends code alone on its line back as a block with a new line after it
    if (text.text.endsWith("\n") && !original.text.endsWith("\n")) {
      text = Td.substring(text, 0, text.text.length() - 1);
    }
    if (text.entities == null || text.entities.length == 0) {
      return text;
    }
    try {
      Set<String> hashtags = hashtagsOf(original);
      List<TdApi.TextEntity> entities = new ArrayList<>(text.entities.length);
      for (TdApi.TextEntity entity : text.entities) {
        List<String> words = wordsOf(Td.substring(text.text, entity));
        if (!Td.isMonospaceTextOrBlock(entity.type) || !hashtags.containsAll(words)) {
          entities.add(entity);
          continue;
        }
        int end = entity.offset;
        for (String hashtag : words) {
          int start = text.text.indexOf(hashtag, end);
          end = start + hashtag.length();
          TdApi.TextEntityType newEntityType = new TdApi.TextEntityTypeHashtag();
          entities.add(new TdApi.TextEntity(start, hashtag.length(), newEntityType));
        }
      }

      return new TdApi.FormattedText(text.text, entities.toArray(new TdApi.TextEntity[0]));
    } catch (Exception e) {
      return text;
    }
  }

  private static Set<String> hashtagsOf (TdApi.FormattedText text) {
    Set<String> hashtags = new HashSet<>();
    if (text.entities != null) {
      for (TdApi.TextEntity entity : text.entities) {
        if (Td.isHashtag(entity.type)) {
          hashtags.add(Td.substring(text.text, entity));
        }
      }
    }
    return hashtags;
  }

  private static List<String> wordsOf (String text) {
    return Arrays.asList(text.trim().split("\\s+"));
  }
}
