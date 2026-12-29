package org.skriptlang.skriptio.utility.web;

import org.skriptlang.skriptio.utility.Resource;

import java.io.Closeable;

public interface Transaction extends Resource, Closeable {

    String getMethod();

    void setMethod(String mode);

    String getContentType();

    void setContentType(String type);

    String getHeader(String header);

    void setHeader(String header, String type);

}
