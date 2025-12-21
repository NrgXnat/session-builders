/*
 * SessionBuilders: org.nrg.ulog.MicroLog
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ulog;

import java.io.Closeable;
import java.io.IOException;


public interface MicroLog extends Closeable {
    /**
     * Logs a message to this micro log.
     * @param s the message to log
     * @throws IOException if an I/O error occurs during logging
     */
    void log(String s) throws IOException;

    /**
     * Logs a message along with an exception stack trace to this micro log.
     * @param s the message to log
     * @param t the throwable whose stack trace should be logged
     * @throws IOException if an I/O error occurs during logging
     */
    void log(String s, Throwable t) throws IOException;

    /**
     * Checks whether any messages have been logged to this micro log.
     * @return true if messages have been logged, false otherwise
     */
    boolean hasMessages();
}
