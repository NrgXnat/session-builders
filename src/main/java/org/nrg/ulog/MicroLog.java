/**
 * Copyright (c) 2008,2010 Washington University
 */
package org.nrg.ulog;

import java.io.Closeable;
import java.io.IOException;


/**
 * @author Kevin A. Archie <karchie@wustl.edu>
 *
 */
public interface MicroLog extends Closeable {
    void log(String s) throws IOException;
    void log(String s, Throwable t) throws IOException;
    boolean hasMessages();
}
