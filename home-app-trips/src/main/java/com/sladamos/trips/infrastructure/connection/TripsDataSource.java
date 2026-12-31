package com.sladamos.trips.infrastructure.connection;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.logging.Logger;
import javax.sql.DataSource;

/** Opens every connection about trips where {@link TripsDatabase} points at that moment. */
public class TripsDataSource implements DataSource {

    private final TripsDatabase tripsDatabase;

    public TripsDataSource(TripsDatabase tripsDatabase) {
        this.tripsDatabase = tripsDatabase;
    }

    @Override
    public Connection getConnection() throws SQLException {
        DataSource target = tripsDatabase.target();
        return target.getConnection();
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        DataSource target = tripsDatabase.target();
        return target.getConnection(username, password);
    }

    @Override
    public PrintWriter getLogWriter() {
        return null;
    }

    @Override
    public void setLogWriter(PrintWriter out) {
        throw new UnsupportedOperationException("The trips data source keeps no log writer");
    }

    @Override
    public void setLoginTimeout(int seconds) {
        throw new UnsupportedOperationException("The trips data source keeps no login timeout");
    }

    @Override
    public int getLoginTimeout() {
        return 0;
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        throw new SQLFeatureNotSupportedException("The trips data source keeps no logger");
    }

    @Override
    public <T> T unwrap(Class<T> type) throws SQLException {
        if (type.isInstance(this)) {
            return type.cast(this);
        }
        throw new SQLException("The trips data source wraps nothing of " + type.getName());
    }

    @Override
    public boolean isWrapperFor(Class<?> type) {
        return type.isInstance(this);
    }
}
