/**
 * Copyright (c) 2008 Washington University
 */
package org.nrg.io;

import java.io.File;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 *
 */
public final class ScanCatalogFileWriterFactory
extends AbstractRelativePathWriterFactory implements RelativePathWriterFactory {
  public ScanCatalogFileWriterFactory(final File root) {
    super(root, "scan_%s_catalog.xml");
  }
}
