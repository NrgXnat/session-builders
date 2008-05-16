/**
 * $Id: BeanBuilder.java,v 1.2.4.2 2008/03/14 17:23:29 karchie Exp $
 * Copyright (c) 2007 Washington University
 */
package org.nrg.session;

import java.util.Collection;

import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ExtAttrValue;
import org.nrg.xdat.bean.base.BaseElement;

/**
 * @author Kevin A. Archie <karchie@npg.wustl.edu>
 */
public interface BeanBuilder {
  public Collection<BaseElement> buildBeans(ExtAttrValue value) throws ConversionFailureException;
}
