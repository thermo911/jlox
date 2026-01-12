plugins {
    id("java")
}

group = "com.github.thermo911"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.test {
    useJUnitPlatform()
}

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.0")
    }
}

val generatedSrcDir = layout.buildDirectory.dir("generated/lox/src/main/java/").get().asFile

val genAstTask = tasks.register("genAst") {
    doLast {
        LoxAstGenerator("Expr", "com.github.thermo911", listOf(
            "Assign   : Token name, Expr value",
            "Binary   : Expr left, Token operator, Expr right",
            "Call     : Expr callee, Token paren, List<Expr> arguments",
            "Grouping : Expr expression",
            "Literal  : Object value",
            "Logical  : Expr left, Token operator, Expr right",
            "Unary    : Token operator, Expr right",
            "Variable : Token name"
        )).generate(generatedSrcDir)
        LoxAstGenerator("Stmt", "com.github.thermo911", listOf(
            "Expression : Expr expression",
            "If         : Expr condition, Stmt thenBranch, Stmt elseBranch",
            "Print      : Expr expression",
            "Var        : Token name, Expr initializer",
            "While      : Expr condition, Stmt body",
            "Block      : List<Stmt> statements"
        )).generate(generatedSrcDir)
    }
}

tasks.build { dependsOn(genAstTask) }

sourceSets {
    main {
        java {
            srcDir(generatedSrcDir)
        }
    }
}