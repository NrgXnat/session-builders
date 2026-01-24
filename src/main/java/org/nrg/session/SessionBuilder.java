/*
 * SessionBuilders: org.nrg.session.SessionBuilder
 * XNAT http://www.xnat.org
 * Copyright (c) 2017, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.session;

import org.apache.commons.lang.StringEscapeUtils;
import org.nrg.attr.AttrAdapter;
import org.nrg.attr.ConversionFailureException;
import org.nrg.attr.ExtAttrDef;
import org.nrg.attr.ExtAttrValue;
import org.nrg.xdat.bean.XnatImagesessiondataBean;
import org.nrg.xdat.bean.base.BaseElement;
import org.nrg.xdat.bean.base.BaseElement.UnknownFieldException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Abstract base class for building XNAT imaging session metadata from native image formats.
 * <p>
 * This class provides the framework for converting imaging data (e.g., DICOM, ECAT) into
 * XNAT session metadata XML. Subclasses implement format-specific logic for extracting
 * attributes and building session beans.
 * </p>
 * <p>
 * SessionBuilder supports both direct execution via {@link #run()} and asynchronous
 * execution via {@link #call()}. The builder can write session metadata to either a
 * file or a provided Writer, and handles pre-archive path configuration when needed.
 * </p>
 *
 * @author XNAT Team
 */
public abstract class SessionBuilder implements Runnable, Callable<XnatImagesessiondataBean> {

    private final Logger logger = LoggerFactory.getLogger(SessionBuilder.class);

    private final File sessionDir;
    private final File file;
    private final Writer writer;
    private final String desc;
    private boolean isInPrearc = true;
    private final Map<String, String> _parameters = new ConcurrentHashMap<>();

    /**
     * Constructs a session builder with the specified configuration.
     *
     * @param sessionDir the directory containing session files
     * @param desc a human-readable description of the session source
     * @param writer optional writer for outputting session XML (null to use file)
     * @param file optional file for outputting session XML (null to use writer)
     * @throws IllegalArgumentException if both writer and file are null
     */
    protected SessionBuilder(final File sessionDir, final String desc, final Writer writer, final File file) {
        this.sessionDir = sessionDir;
        this.desc = desc;
        if (null == writer && null == file) {
            throw new IllegalArgumentException("Either writer or file must be non-null");
        }
        this.writer = writer;
        this.file = file;
    }

    /**
     * Constructs a session builder that outputs to a Writer.
     *
     * @param sessionDir the directory containing session files
     * @param desc a human-readable description of the session source
     * @param writer the writer for outputting session XML
     */
    protected SessionBuilder(final File sessionDir, final String desc, final Writer writer) {
        this(sessionDir, desc, writer, null);
    }

    /**
     * Constructs a session builder that outputs to a file.
     *
     * @param sessionDir the directory containing session files
     * @param desc a human-readable description of the session source
     * @param file the file for outputting session XML
     */
    protected SessionBuilder(final File sessionDir, final String desc, final File file) {
        this(sessionDir, desc, null, file);
    }

    /**
     * Exception thrown when session building fails due to non-unique session identification.
     * <p>
     * This occurs when the input data contains either zero sessions or multiple sessions
     * when exactly one is expected.
     */
    public final static class NoUniqueSessionException extends Exception {
        private final static long serialVersionUID = 1L;
        private final String[] ids;

        /**
         * Constructs an exception for non-unique session identification.
         *
         * @param ids the session IDs found (empty if none, multiple if ambiguous)
         */
        public NoUniqueSessionException(final String...ids) {
            super(buildMessage(ids));
            this.ids = ids;
        }

        /**
         * Gets the session IDs that caused the exception.
         *
         * @return the session IDs found
         */
        public String[] getIDs() { return ids; }

        private static String buildMessage(final String...ids) {
            if (ids.length > 0) {
                return "Multiple sessions found: " + Arrays.toString(ids);
            } else {
                return "No session found";
            }
        }
    }

    /**
     * Gets a human-readable description of the session being built.
     * Typically includes information about the number of scans, files, or other relevant details.
     * @return descriptive information about the session
     */
    public abstract String getSessionInfo();

    /**
     * Configures whether the session is in the prearchive.
     * <p>
     * When true, the builder will use relative paths and set the prearchive path
     * in the generated session metadata.
     *
     * @param isInPrearchive true if the session is in the prearchive
     * @return this builder for method chaining
     */
    public final SessionBuilder setIsInPrearchive(boolean isInPrearchive) {
        this.isInPrearc = isInPrearchive;
        return this;
    }

    /**
     * Sets the prearchive path in the session metadata if in prearchive mode.
     *
     * @param session the session bean to update
     * @return the updated session bean
     * @throws IOException if an I/O error occurs
     */
    public final XnatImagesessiondataBean setPrearchivePath(final XnatImagesessiondataBean session) throws IOException {
        if (isInPrearc) {
            session.setPrearchivepath(StringEscapeUtils.escapeXml(sessionDir.getAbsolutePath()));
        }
        return session;
    }

    /**
     * Indicates whether relative paths should be used in file references.
     *
     * @return true if in prearchive mode and relative paths should be used
     */
    public final boolean useRelativePaths() { return isInPrearc; }

    /**
     * Gets a copy of the session builder parameters.
     *
     * @return a map of parameter names to values
     */
    public final Map<String, String> getParameters() {
        return new HashMap<>(_parameters);
    }

    /**
     * Sets the session builder parameters.
     * <p>
     * Parameters can be used to customize session building behavior, such as
     * anonymization settings, timezone preferences, or format-specific options.
     *
     * @param parameters the parameters to set
     */
    public final void setParameters(final Map<String, String> parameters) {
        _parameters.clear();
        _parameters.putAll(parameters);
    }

    public static <S,V> List<ExtAttrValue> getValues(final AttrAdapter<S,V> adapter,
            final Map<ExtAttrDef<S>,Throwable> failures) {
            return adapter.getValues(failures);
    }

    public static <S,V> List<ExtAttrValue> getValues(final AttrAdapter<S,V> adapter,
            final Map<S,V> given, final Map<ExtAttrDef<S>,Throwable> failures) {
            return adapter.getValuesGiven(given, failures);
    }


    public static Collection<ExtAttrValue> setValues(final BaseElement data, final Collection<ExtAttrValue> values, final String... skips) {
        return setValues(data, values, null, skips);
    }

    /**
     * Sets values in the given bean corresponding to the given external attribute values
     * @param data Bean in which values should be set
     * @param values External attribute values
     * @param builders Map of BeanBuilders to handle sub-beans (null for no builders)
     * @param skips Attributes to be skipped; these are usually handled explicitly by the caller
     * @return A collection of attribute value objects.
     */
    public static Collection<ExtAttrValue> setValues(final BaseElement data, final Collection<ExtAttrValue> values, final Map<String,BeanBuilder> builders, final String... skips) {
        final Logger logger = LoggerFactory.getLogger(SessionBuilder.class);
        final Collection<ExtAttrValue> skipped = new LinkedList<>();
        final Set<String> skip = new HashSet<>(Arrays.asList(skips == null ? new String[0] : skips));

        for (final ExtAttrValue val : values) {
            final String name = val.getName();
            if (skip.contains(name)) {
                skipped.add(val);
            } else if (null != builders && builders.containsKey(name)) {
                try {
                    for (final BaseElement bean : builders.get(name).buildBeans(val)) {
                        try {
                            data.setReferenceField(name, bean);
                        } catch (UnknownFieldException e) {
                            String beanText;
                            if (bean != null) {
                                StringWriter writer = new StringWriter();
                                try {
                                    bean.toXML(writer);
                                    writer.flush();
                                    beanText = writer.toString();
                                } catch (Exception e1) {
                                    beanText = "(error serializing bean value)";
                                }
                            } else {
                                beanText = "Null value submitted";
                            }
                            logger.info(getUnknownFieldMessage(name, beanText));
                        }
                    }
                } catch (ConversionFailureException e) {
                    logger.info("Bad content for " + name + ": " + val, e);
                }
            } else {
                if (null != val.getText()) {
                    try {
                        data.setDataField(name, val.getText());
                    } catch (UnknownFieldException e) {
                        logger.info(getUnknownFieldMessage(name, val.getText()));
                    } catch (IllegalArgumentException e) {
                        logger.info("bad value for " + name, e);
                    }
                }
                for (final Map.Entry<String,String> me : val.getAttrs().entrySet()) {
                    try {
                        data.setDataField(name + "/" + me.getKey(), me.getValue());
                    } catch (UnknownFieldException e) {
                        logger.info(getUnknownFieldMessage(name + "/" + me.getKey(), me.getValue()));
                    } catch (IllegalArgumentException e) {
                        logger.info("bad value for " + name + "/" + me.getKey(), e);
                    }
                }
            }
        }

        return skipped;
    }

    private static String getUnknownFieldMessage(final String name, final String value) {
        return "Attempt to set unknown field \"" + name + "\" with the value \"" + value + "\". Note that this doesn't necessarily indicate a problem: some fields are specified for processing or control purposes that aren't recognized at the session object level.";
    }

    /**
     * Reads all the files in the study directory, extract the necessary
     * attributes, translate as needed, and write the session description.
     * @param writer the Writer to which output should be sent
     */
    private XnatImagesessiondataBean writeSession(final Writer writer) throws IOException,NoUniqueSessionException {
        try {
            XnatImagesessiondataBean session = call();
            if (null == session) {
                throw new NoUniqueSessionException();
            }
            session.toXML(writer, true);
            return session;
        } catch (IOException | NoUniqueSessionException | RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            writer.close();
        }
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public final void run() {
        try {
            final Writer writer;
            if (null == this.writer) {
                boolean made = file.getParentFile().mkdirs();
                if (logger.isDebugEnabled()) {
                    final String path = file.getParentFile().getPath();
                    logger.debug(made ? "Created " + path : "Found " + path);
                }
                final FileOutputStream fos = new FileOutputStream(file);
                try {
                    logger.trace("locking {}", file);
                    fos.getChannel().lock();
                    logger.debug("locked {}", file);
                } catch (IOException e) {
                    logger.warn("unable to obtain lock on " + file, e);
                }
                writer = new BufferedWriter(new OutputStreamWriter(fos));
            } else {
                writer = this.writer;
            }
            try {
                writeSession(writer);
                logger.info("Wrote session XML for {}: {}", desc, getSessionInfo());
            } catch (IOException e) {
                throw e;
            } catch (NoUniqueSessionException e) {
                logger.error(desc + " must contain exactly one session", e);
            } catch (Exception e) {
                logger.error("Unable to write session XML for " + desc, e);
            } finally {
                writer.close();
            }
        } catch (IOException e) {
            logger.error(desc + " write failed", e);
        }
    }
}
