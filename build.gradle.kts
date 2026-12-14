plugins {
    java
}

group = "com.oldelivery"
version = "1.1.6"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io")
    maven("https://repo.helpch.at/releases")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21-R0.1-SNAPSHOT")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7")
    compileOnly("me.clip:placeholderapi:2.12.2")
    testImplementation("io.papermc.paper:paper-api:1.21-R0.1-SNAPSHOT")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    filteringCharset = "UTF-8"
}

val regressionTest = tasks.register<JavaExec>("regressionTest") {
    group = "verification"
    description = "Runs dependency-free delivery rule regression tests."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.oldelivery.DeliveryStartRulesTest")
}

val npcServiceTest = tasks.register<JavaExec>("npcServiceTest") {
    group = "verification"
    description = "Runs dependency-light NpcService single-NPC guarantee tests."
    dependsOn(tasks.testClasses)
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("com.oldelivery.NpcServiceTest")
}

tasks.test {
    failOnNoDiscoveredTests.set(false)
}

tasks.check {
    dependsOn(regressionTest, npcServiceTest)
}
