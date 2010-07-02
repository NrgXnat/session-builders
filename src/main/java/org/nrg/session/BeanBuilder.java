/**
 * Copyright (c) 2007,2010 Washington University
 */
package org.nrg.session;

import java.util.Collection;

import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ExtAttrValue;
import org.nrg.xdat.bean.base.BaseElement;

/**
 * @author Kevin A. Archie <karchie@wustl.edu>
 */
public interface BeanBuilder {
  Collection<? extends BaseElement> buildBeans(ExtAttrValue value) throws ConversionFailureException;
}
