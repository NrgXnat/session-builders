/*
 * SessionBuilders: org.nrg.session.BeanBuilder
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.session;

import java.util.Collection;

import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ExtAttrValue;
import org.nrg.xdat.bean.base.BaseElement;

public interface BeanBuilder {
  /**
   * Builds a collection of XDAT bean elements from the provided external attribute value.
   * @param value the external attribute value to convert
   * @return collection of beans constructed from the attribute value
   * @throws ConversionFailureException if the value cannot be converted to beans
   */
  Collection<? extends BaseElement> buildBeans(ExtAttrValue value) throws ConversionFailureException;
}
