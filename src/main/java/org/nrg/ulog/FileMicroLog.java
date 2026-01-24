/*
 * SessionBuilders: org.nrg.ulog.FileMicroLog
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ulog;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * A micro-logger that writes messages to a file.
 * <p>
 * This logger lazily creates a PrintWriter when the first message is logged.
 * The writer is created in an unsynchronized manner, so this class is not thread-safe.
 * </p>
 */
public final class FileMicroLog implements MicroLog {
    private final File f;
    private final String path;
    private PrintWriter writer = null;

    FileMicroLog(final File f) throws IOException {
	this.f = f;
	path = f.getPath();
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public void close() {
	if (null != writer) { writer.close(); }
	writer = null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasMessages() { return null != writer; }


    private void checkWriter() throws IOException {
	if (null == writer) {
	    writer = new PrintWriter(f);
	}
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void log(final String s) throws IOException {
	checkWriter();
	writer.println(s);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void log(final String s, final Throwable t) throws IOException {
	checkWriter();
	writer.print(s);
	writer.print(": ");
	t.printStackTrace(writer);
	writer.println();
    }

    /**
     * Returns the file path of this logger.
     *
     * @return the absolute file path where messages are logged
     */
    public String toString() {
	return path;
    }
}
