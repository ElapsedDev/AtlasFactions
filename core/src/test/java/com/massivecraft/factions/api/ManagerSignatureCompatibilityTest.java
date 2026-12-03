package com.massivecraft.factions.api;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ManagerSignatureCompatibilityTest {

    private static final String SIGNATURE_RESOURCE = "api/manager-signature.txt";

    private static final List<Class<?>> API_TYPES = Arrays.asList(
            Factions.class,
            FPlayers.class,
            Faction.class,
            FPlayer.class
    );

    @Test
    void managerSurfaceMatchesTheCompatibilitySignature() throws IOException {
        String actualSignature = createSignature();
        InputStream expectedInput = getClass().getClassLoader().getResourceAsStream(SIGNATURE_RESOURCE);

        if (expectedInput == null) {
            Path generatedSignature = Paths.get("build", "generated-api", "manager-signature.txt");
            Files.createDirectories(generatedSignature.getParent());
            Files.write(generatedSignature, actualSignature.getBytes(StandardCharsets.UTF_8));
        }

        assertNotNull(
                expectedInput,
                "Missing API signature resource; a candidate was written under build/generated-api."
        );

        String expectedSignature;
        try (InputStream input = expectedInput) {
            expectedSignature = new String(readAllBytes(input), StandardCharsets.UTF_8);
        }

        assertEquals(expectedSignature, actualSignature, "The supported manager signature changed.");
    }

    private String createSignature() {
        List<String> signature = new ArrayList<>();

        for (Class<?> type : API_TYPES) {
            signature.add(formatType(type));

            Arrays.stream(type.getDeclaredFields())
                    .filter(this::isPublicOrProtected)
                    .filter(field -> !field.isSynthetic())
                    .map(this::formatField)
                    .sorted()
                    .forEach(signature::add);

            Arrays.stream(type.getDeclaredConstructors())
                    .filter(this::isPublicOrProtected)
                    .filter(constructor -> !constructor.isSynthetic())
                    .map(this::formatConstructor)
                    .sorted()
                    .forEach(signature::add);

            Arrays.stream(type.getDeclaredMethods())
                    .filter(this::isPublicOrProtected)
                    .filter(method -> !method.isSynthetic() && !method.isBridge())
                    .map(this::formatMethod)
                    .sorted()
                    .forEach(signature::add);

            signature.add("");
        }

        return String.join("\n", signature);
    }

    private String formatType(Class<?> type) {
        return "TYPE " + modifiers(type.getModifiers()) + " " + type.getName();
    }

    private String formatField(Field field) {
        return "FIELD " + modifiers(field.getModifiers()) + " "
                + field.getGenericType().getTypeName() + " " + field.getName();
    }

    private String formatConstructor(Constructor<?> constructor) {
        return "CONSTRUCTOR " + modifiers(constructor.getModifiers()) + " "
                + constructor.getDeclaringClass().getName() + "(" + parameters(constructor.getGenericParameterTypes())
                + ")";
    }

    private String formatMethod(Method method) {
        return "METHOD " + modifiers(method.getModifiers()) + " "
                + method.getGenericReturnType().getTypeName() + " " + method.getName()
                + "(" + parameters(method.getGenericParameterTypes()) + ")";
    }

    private String parameters(Type[] parameterTypes) {
        return Arrays.stream(parameterTypes)
                .map(Type::getTypeName)
                .collect(Collectors.joining(","));
    }

    private String modifiers(int modifiers) {
        return Arrays.stream(Modifier.toString(modifiers).split(" "))
                .filter(value -> !value.isEmpty())
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.joining(" "));
    }

    private boolean isPublicOrProtected(Member member) {
        return Modifier.isPublic(member.getModifiers()) || Modifier.isProtected(member.getModifiers());
    }

    private byte[] readAllBytes(InputStream input) throws IOException {
        byte[] buffer = new byte[8192];
        int read;

        try (java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }
}
