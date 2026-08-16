package com.fastmapper;


import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Parameter;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class FastMapper<T> {

    private static final ConcurrentHashMap<Class<?>, FastMapper<?>> CACHE = new ConcurrentHashMap<>();

    private final Class<T> recordClass;
    private final Constructor<T> constructor;
    private final MethodHandle constructorHandle;
    private final String[] parameterNames;
    private final Class<?>[] parameterTypes;

    @SuppressWarnings("unchecked")
    public static <T> FastMapper<T> of(Class<T> recordClass) {
        if (!recordClass.isRecord()) {
            throw new IllegalArgumentException("FastMapper only supports Java Record types.");
        }
        return (FastMapper<T>) CACHE.computeIfAbsent(recordClass, FastMapper::new);
    }

    private FastMapper(Class<T> recordClass) {
        this.recordClass = recordClass;
        try {
            RecordComponentInfo info = extractCanonicalConstructor(recordClass);
            this.constructor = info.constructor();
            this.parameterNames = info.names();
            this.parameterTypes = info.types();

            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            this.constructorHandle = lookup.unreflectConstructor(this.constructor);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize FastMapper for " + recordClass.getName(), e);
        }
    }

    public List<T> mapResultSet(ResultSet rs) throws SQLException {
        List<T> results = new ArrayList<>();
        while (rs.next()) {
            results.add(mapRow(rs));
        }
        return results;
    }

    public T mapRow(ResultSet rs) throws SQLException {
        Object[] args = new Object[parameterNames.length];
        for (int i = 0; i < parameterNames.length; i++) {
            String colName = parameterNames[i];
            Class<?> paramType = parameterTypes[i];

            Object value = rs.getObject(colName);
            args[i] = convertValue(value, paramType);
        }

        try {
            return (T) constructorHandle.invokeWithArguments(args);
        } catch (Throwable t) {
            throw new SQLException("Failed to instantiate record " + recordClass.getSimpleName(), t);
        }
    }

    private Object convertValue(Object raw, Class<?> targetType) {
        if (raw == null) return null;
        if (targetType.isAssignableFrom(raw.getClass())) return raw;

        // Basic type conversions for DB drivers
        if (targetType == Long.class || targetType == long.class) return ((Number) raw).longValue();
        if (targetType == Integer.class || targetType == int.class) return ((Number) raw).intValue();
        if (targetType == Double.class || targetType == double.class) return ((Number) raw).doubleValue();
        if (targetType == String.class) return raw.toString();

        return raw;
    }

    private record RecordComponentInfo<T>(Constructor<T> constructor, String[] names, Class<?>[] types) {}

    @SuppressWarnings("unchecked")
    private RecordComponentInfo extractCanonicalConstructor(Class<T> clazz) {
        var components = clazz.getRecordComponents();
        Class<?>[] paramTypes = new Class<?>[components.length];
        String[] paramNames = new String[components.length];

        for (int i = 0; i < components.length; i++) {
            paramTypes[i] = components[i].getType();
            paramNames[i] = components[i].getName();
        }

        try {
            Constructor<T> canonical = clazz.getDeclaredConstructor(paramTypes);
            return new RecordComponentInfo(canonical, paramNames, paramTypes);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("Canonical constructor not found for record " + clazz.getName(), e);
        }
    }
}
