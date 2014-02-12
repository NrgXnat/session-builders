/*
 * org.nrg.ulog.MicroLogFactory
 * XNAT http://www.xnat.org
 * Copyright (c) 2014, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 *
 * Last modified 2/11/14 4:21 PM
 */
package org.nrg.ulog;

import java.io.IOException;


public interface MicroLogFactory {
  public MicroLog getLog(String label) throws IOException;
}
