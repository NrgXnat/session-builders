/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.ulog;

import java.io.IOException;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public interface MicroLogFactory {
  public MicroLog getLog(String label) throws IOException;
}
