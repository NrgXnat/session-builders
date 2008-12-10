/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.ulog;

import java.io.IOException;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public interface MicroLog {
  public void log(String s) throws IOException;
  public void log(String s, Throwable t) throws IOException;
  public boolean hasMessages();
  public void close() throws IOException;
}
