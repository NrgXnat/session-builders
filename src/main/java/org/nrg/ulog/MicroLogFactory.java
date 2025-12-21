/*
 * SessionBuilders: org.nrg.ulog.MicroLogFactory
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.ulog;

import java.io.IOException;


public interface MicroLogFactory {
  /**
   * Creates or retrieves a micro log with the specified label.
   * @param label the label identifying the log
   * @return a micro log instance for the specified label
   * @throws IOException if an I/O error occurs during log creation
   */
  public MicroLog getLog(String label) throws IOException;
}
