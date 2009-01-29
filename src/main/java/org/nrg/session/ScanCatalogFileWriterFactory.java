/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.session;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;


/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class ScanCatalogFileWriterFactory implements RelativePathWriterFactory {
  private final static String CATALOG_NAME_FORMAT = "scan_%s_catalog.xml";
  private final File dir;
  
  public ScanCatalogFileWriterFactory(final File dir) {
    this.dir = dir;
  }
  
  /* (non-Javadoc)
   * @see org.nrg.session.WriterFactory#getWriter(java.lang.String)
   */
  public RelativePathWriter getWriter(final String label) throws IOException {
    final String rpath = String.format(CATALOG_NAME_FORMAT, label);
    final File out = new File(dir, rpath);
    return new RelativePathWriter(new FileWriter(new File(dir, rpath)), out, rpath);
  }
}
