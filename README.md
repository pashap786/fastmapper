# FastMapper

[![Java Version](https://img.shields.io/badge/Java-17%2B-blue.svg)](https://oracle.com/java)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

**FastMapper** is a lightweight, zero-dependency JDBC object mapping library built specifically for modern Java 17+ `record` types. Created by Pasha Utt.

Standard ORM tools and JDBC mappers often rely heavily on traditional reflection, introducing runtime performance overhead and configuration bloat. FastMapper utilizes Java's `java.lang.invoke.MethodHandle` API to inspect record canonical constructors once and instantiate target instances directly—delivering near-raw JDBC performance with the convenience of a fluent SQL query builder.

---

## Key Features

* **Zero Reflection Overhead:** Employs `MethodHandle.invokeWithArguments()` to instantiate canonical record constructors directly without reflection latency.
* **Java 17+ Record Native:** Built specifically for immutable Java `record` types out of the box.
* **Fluent Query Builder:** Provides a clean, chainable API (`QueryBuilder.selectFrom(...)`) to eliminate boilerplate SQL prep and parameter binding.
* **Zero External Dependencies:** Pure Java 17 implementation with no third-party libraries, bytecode generation, or runtime transitive bloat.
* **Automatic Metadata Caching:** Computes and caches record component metadata on first lookup using thread-safe concurrent primitives.

---

## Installation

### Maven

Add JitPack to your `pom.xml` repositories:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>[https://jitpack.io](https://jitpack.io)</url>
    </repository>
</repositories>