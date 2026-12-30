plugins { kotlin("jvm") version "2.5.20-Beta1" }

group = "su.funtime"
version = "1.0.1"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

kotlin { jvmToolchain(25) }

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.273-stable")
    compileOnly(files(providers.gradleProperty("funLibraryJar")
        .orElse("E:/Projects/D/Project/aeth_jopa/FunLibrary/target/FunLibrary-1.0-SNAPSHOT.jar")))
    compileOnly(files(providers.gradleProperty("funItemsJar")
        .orElse("E:/Projects/FunItems/build/libs/FunItems-1.0.0.jar")))
    compileOnly(files(providers.gradleProperty("funLootsJar")
        .orElse("E:/Projects/FunLoots/build/libs/FunLoots-1.0.0.jar")))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

tasks.processResources {
    filesMatching("plugin.yml") { expand("version" to project.version) }
}
tasks.test { useJUnitPlatform() }

configurations.testImplementation { extendsFrom(configurations.compileOnly.get()) }

tasks.register<Sync>("bundle") {
    into(layout.buildDirectory.dir("plugins"))
    from(tasks.jar)
    from("distribution")
}
tasks.build { dependsOn("bundle") }
