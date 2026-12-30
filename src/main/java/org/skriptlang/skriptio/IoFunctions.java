package org.skriptlang.skriptio;

import ch.njol.skript.lang.function.Functions;
import ch.njol.skript.registrations.Classes;
import org.skriptlang.skript.addon.SkriptAddon;
import org.skriptlang.skript.common.function.DefaultFunction;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;

public class IoFunctions {

    public static void registerFunctions(SkriptAddon addon) {
        Functions.register(DefaultFunction.builder(addon, "file", URI.class)
                .description("Converts something into a file/resource path.")
                .examples(
                        """
                            set {_file} to file("MyFile.txt")""",
                        """
                            create file file("./storage/%now%.json"):
                                set the json content of the file to {_data::*}""",
                        """
                            set {_image} to random element out of {_images::*}
                            set {_file} to file("images/%{_image}%.png")
                            transfer {_file} to the response"""
                )
                .since("1.0.0")
                .parameter("path", Object.class)
                .build(args -> {
                    Object object = args.get("path");
                    if (object == null) {
                        return null;
                    }
                    try {
                        return switch (object) {
                            case URI uri -> uri;
                            case URL url -> url.toURI();
                            case File file -> file.toURI();
                            case Path path -> path.toUri();
                            default -> SkriptIO.uri(Classes.toString(object));
                        };
                    } catch (URISyntaxException | IllegalArgumentException ex) {
                        return null;
                    }
                }));

        Functions.register(DefaultFunction.builder(addon, "joinPaths", URI.class)
                .description("Joins multiple parts into a single file/resource path.")
                .examples(
                        """
                            set {_folder} to ./folder/
                            set {_file} to joinPaths({_folder}, "MyFile.txt")
                            # ./folder/MyFile.txt""",
                        """
                            create file joinPaths("./storage/", {_file name}, ".json"):
                                set the json content of the file to {_data::*}
                            # ./storage/<file name>.json""",
                        """
                            set {_folder} to ./website/
                            open a website:
                                set {_file} to joinPaths({_folder}, the request's path)
                                transfer {_file} to the response
                                # ./website/..."""
                )
                .since("1.0.0")
                .parameter("paths", Object[].class)
                .build(args -> {
                    Object[] paths = args.get("paths");
                    StringBuilder builder = new StringBuilder();
                    for (Object object : paths) {
                        String part;
                        if (object instanceof URI uri) {
                            part = uri.getPath();
                        } else {
                            part = Classes.toString(object);
                        }

                        if (part.startsWith("/") && !builder.isEmpty() && builder.charAt(builder.length() - 1) == '/') {
                            builder.append(part.substring(1));
                        } else {
                            builder.append(part);
                        }
                    }
                    return SkriptIO.uri(builder.toString());
                }));
    }

}
