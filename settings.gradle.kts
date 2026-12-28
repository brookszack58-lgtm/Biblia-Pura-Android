pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("androidx.*")
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
      }
    }
    maven { url = uri("https://cache-redirector.jetbrains.com/repo1.maven.org/maven2") }
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google {
      content {
        includeGroupByRegex("androidx.*")
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
      }
    }
    maven { url = uri("https://cache-redirector.jetbrains.com/repo1.maven.org/maven2") }
    mavenCentral()
  }
}

rootProject.name = "Biblia Pura"

include(":app")
