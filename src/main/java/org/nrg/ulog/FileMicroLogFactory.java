/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.ulog;

import java.io.File;
import java.io.IOException;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class FileMicroLogFactory implements MicroLogFactory {
  private final File dir;
  
  public FileMicroLogFactory(final File dir) {
    this.dir = dir;
  }
  
  /* (non-Javadoc)
   * @see org.nrg.ulog.MicroLogFactory#getLog(java.lang.String)
   */
  public MicroLog getLog(String label) throws IOException {
    if (null == dir) {
      return new FileMicroLog(new File(label));
    } else {
      return new FileMicroLog(new File(dir, label));
    }
  }
}
