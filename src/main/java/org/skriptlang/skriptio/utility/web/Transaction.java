package org.skriptlang.skriptio.utility.web;

import org.skriptlang.skriptio.utility.Resource;

import java.io.Closeable;

public interface Transaction extends Resource, Closeable {

    String getMethod();

    String getContentType();

    String getHeader(String header);

}
