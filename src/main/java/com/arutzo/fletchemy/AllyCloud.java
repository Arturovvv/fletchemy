package com.arutzo.fletchemy;

/**
 * Доступ к дополнительным настройкам нашего облака.
 */
public interface AllyCloud {

    void fletchemy$setAlliesOnly(boolean alliesOnly);

    void fletchemy$setInitialWaiting(boolean waiting);
}