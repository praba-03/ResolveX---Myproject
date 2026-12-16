package com.ResolveX.ResolveX.security;

import org.hibernate.resource.jdbc.spi.StatementInspector;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MySqlLockSqlInspector implements StatementInspector {

    private static final long serialVersionUID = 1L;
    private static final AtomicBoolean lockingReadObserved = new AtomicBoolean();

    @Override
    public String inspect(String sql) {
        if (sql.toLowerCase(Locale.ROOT).contains("for update")) {
            lockingReadObserved.set(true);
        }
        return sql;
    }

    public static void reset() {
        lockingReadObserved.set(false);
    }

    public static boolean wasLockingReadObserved() {
        return lockingReadObserved.get();
    }
}
