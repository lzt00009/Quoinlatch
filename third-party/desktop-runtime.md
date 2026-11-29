# Desktop runtime classpath

Source: `./mvnw dependency:list -DincludeScope=runtime` in `desktop/`, on Linux x86_64. Platform-specific JavaFX and jFUSE classifiers for other operating systems are not in this list.

Each row is a resolved runtime artifact. License and copyright holder are copied from that artifact's published POM. If the POM does not state them, the cell says so. Parent POMs are not expanded. This is not a legal opinion.

| Group | Artifact | Version | POM name | Copyright holder stated in POM | License stated in POM | Project URL |
|---|---|---|---|---|---|---|
| at.favre.lib | hkdf | 2.0.0 | HKDF-RFC5869 | not stated in this POM | not stated in this POM | https://github.com/patrickfav/hkdf |
| ch.qos.logback | logback-classic | 1.6.6 | Logback Classic Module | not stated in this POM | not stated in this POM |  |
| ch.qos.logback | logback-core | 1.6.6 | Logback Core Module | not stated in this POM | not stated in this POM |  |
| com.auth0 | java-jwt | 4.6.2 | java jwt | Auth0 | The MIT License (MIT) (https://raw.githubusercontent.com/auth0/java-jwt/master/LICENSE) | https://github.com/auth0/java-jwt |
| com.fasterxml.jackson.core | jackson-annotations | 2.21 | Jackson-annotations | not stated in this POM | The Apache Software License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0.txt) | https://github.com/FasterXML/jackson |
| com.fasterxml.jackson.core | jackson-core | 2.21.8 | Jackson-core | not stated in this POM | The Apache Software License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0.txt) | https://github.com/FasterXML/jackson-core |
| com.fasterxml.jackson.core | jackson-databind | 2.21.8 | jackson-databind | not stated in this POM | The Apache Software License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0.txt) | https://github.com/FasterXML/jackson |
| com.fasterxml.jackson.datatype | jackson-datatype-jsr310 | 2.21.8 | Jackson datatype: JSR310 | Nick Williams | not stated in this POM |  |
| com.github.ben-manes.caffeine | caffeine | 3.3.1 | Caffeine cache | Ben Manes | Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0.txt) | https://github.com/ben-manes/caffeine |
| com.github.hypfvieh | dbus-java-core | 4.3.1 | ${project.artifactId} | not stated in this POM | not stated in this POM |  |
| com.github.hypfvieh | dbus-java-transport-native-unixsocket | 4.3.1 | ${project.artifactId} | not stated in this POM | not stated in this POM |  |
| com.google.code.gson | gson | 2.14.0 | Gson | not stated in this POM | Apache-2.0 (https://www.apache.org/licenses/LICENSE-2.0.txt) |  |
| com.google.dagger | dagger | 2.60.1 | Dagger | Google, Inc. | Apache 2.0 (https://www.apache.org/licenses/LICENSE-2.0.txt) | https://github.com/google/dagger |
| com.google.errorprone | error_prone_annotations | 2.50.0 | error-prone annotations | not stated in this POM | Apache 2.0 (http://www.apache.org/licenses/LICENSE-2.0.txt) |  |
| com.google.guava | failureaccess | 1.0.3 | Guava InternalFutureFailureAccess and InternalFutures | not stated in this POM | not stated in this POM |  |
| com.google.guava | guava | 33.5.0-jre | Guava: Google Core Libraries for Java | not stated in this POM | not stated in this POM | https://github.com/google/guava |
| com.google.guava | listenablefuture | 9999.0-empty-to-avoid-conflict-with-guava | Guava ListenableFuture only | not stated in this POM | not stated in this POM |  |
| com.google.j2objc | j2objc-annotations | 3.1 | J2ObjC Annotations | Tom Ball; Google | Apache License, Version 2.0 (http://www.apache.org/licenses/LICENSE-2.0.txt) | https://github.com/google/j2objc/ |
| com.nimbusds | nimbus-jose-jwt | 10.10 | Nimbus JOSE+JWT | Connect2id Ltd.; Vladimir Dzhuvinov | The Apache Software License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0.txt) | https://bitbucket.org/connect2id/nimbus-jose-jwt |
| com.nulab-inc | zxcvbn | 1.9.0 | zxcvbn4j | Yuichi Watanabe | MIT License (http://www.opensource.org/licenses/mit-license.php) | https://github.com/nulab/zxcvbn4j |
| com.tobiasdiez | easybind | 2.2 | EasyBind | Tobias Diez; Tomas Mikula | The BSD 2-Clause License (http://opensource.org/licenses/BSD-2-Clause) | https://github.com/tobiasdiez/EasyBind |
| de.swiesend | secret-service | 2.0.1-alpha | secret-service | Sebastian Wiesendahl | MIT License (https://opensource.org/licenses/MIT) | https://github.com/swiesend/secret-service |
| io.github.coffeelibs | tiny-oauth2-client | 0.8.1 | Tiny OAuth2 Client | Sebastian Stenzel | MIT License (http://www.opensource.org/licenses/mit-license.php) | https://github.com/coffeelibs/tiny-oauth2-client |
| jakarta.inject | jakarta.inject-api | 2.0.1 | Jakarta Dependency Injection | Antoine Sabot-Durand; Red Hat Inc.; Martin Kouba; Tomas Remes; Matej Novotny | The Apache Software License, Version 2.0 (http://www.apache.org/licenses/LICENSE-2.0.txt) | https://github.com/eclipse-ee4j/injection-api |
| javax.inject | javax.inject | 1 | javax.inject | not stated in this POM | The Apache Software License, Version 2.0 (http://www.apache.org/licenses/LICENSE-2.0.txt) | http://code.google.com/p/atinject/ |
| org.apache.commons | commons-lang3 | 3.22.0 | Apache Commons Lang | Daniel Rall; CollabNet, Inc.; Stephen Colebourne; SITA ATS Ltd; Henri Yandell; Steven Caswell; Robert Burrell Donkin; Gary Gregory; The Apache Software Foundation; Fredrik Westermarck; James Carman; Carman Consulting, Inc.; Niall Pemberton; Matt Benson; Joerg Schaible; Oliver Heger; Paul Benedict; Benedikt Ritter; Duncan Jones; Loic Guibert; Rob Tompkins | not stated in this POM | https://commons.apache.org/proper/commons-lang/ |
| org.apache.httpcomponents | httpcore | 4.4.16 | Apache HttpCore | not stated in this POM | not stated in this POM | http://hc.apache.org/httpcomponents-core-ga |
| org.apache.jackrabbit | jackrabbit-webdav | 2.22.5 | Jackrabbit WebDAV Library | not stated in this POM | not stated in this POM |  |
| org.bouncycastle | bcpg-jdk18on | 1.78.1 | Bouncy Castle OpenPGP API | The Legion of the Bouncy Castle Inc. | Bouncy Castle Licence (https://www.bouncycastle.org/licence.html); Apache Software License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) | https://www.bouncycastle.org/java.html |
| org.bouncycastle | bcprov-jdk18on | 1.78.1 | Bouncy Castle Provider | The Legion of the Bouncy Castle Inc. | Bouncy Castle Licence (https://www.bouncycastle.org/licence.html) | https://www.bouncycastle.org/java.html |
| org.bouncycastle | bcutil-jdk18on | 1.78.1 | Bouncy Castle ASN.1 Extension and Utility APIs | The Legion of the Bouncy Castle Inc. | Bouncy Castle Licence (https://www.bouncycastle.org/licence.html) | https://www.bouncycastle.org/java.html |
| org.cryptomator | cryptofs | 2.12.0 | Cryptomator Crypto Filesystem | Sebastian Stenzel; cryptomator.org; Armin Schrenk | GNU Affero General Public License (AGPL) version 3.0 (https://www.gnu.org/licenses/agpl.txt) | https://github.com/cryptomator/cryptofs |
| org.cryptomator | cryptolib | 2.4.0 | Cryptomator Crypto Library | Sebastian Stenzel; cryptomator.org | GNU Affero General Public License (AGPL) version 3.0 (https://www.gnu.org/licenses/agpl.txt) | https://github.com/cryptomator/cryptolib |
| org.cryptomator | fuse-nio-adapter | 7.0.1 | FUSE-NIO-Adapter | Sebastian Stenzel; cryptomator.org | GNU Affero General Public License (AGPL) version 3.0 (https://www.gnu.org/licenses/agpl.txt) | https://github.com/cryptomator/fuse-nio-adapter |
| org.cryptomator | integrations-api | 1.10.1 | Cryptomator Integrations API | Sebastian Stenzel; Skymatic GmbH | GNU Affero General Public License (AGPL) version 3.0 (https://www.gnu.org/licenses/agpl.txt) | https://github.com/cryptomator/integrations-api |
| org.cryptomator | integrations-linux | 1.8.0 | integrations-linux | Armin Schrenk; Skymatic GmbH | GNU Affero General Public License (AGPL) version 3.0 (https://www.gnu.org/licenses/agpl.txt) | http://www.cryptomator.org |
| org.cryptomator | jfuse | 0.8.0 | jFUSE Implementations | not stated in this POM | not stated in this POM | https://github.com/cryptomator/jfuse/tree/develop/jfuse |
| org.cryptomator | jfuse-api | 0.8.0 | jFUSE API | not stated in this POM | not stated in this POM | https://github.com/cryptomator/jfuse/tree/develop/jfuse-api |
| org.cryptomator | jfuse-linux-aarch64 | 0.8.0 | jFUSE Linux aarch64 | not stated in this POM | not stated in this POM | https://github.com/cryptomator/jfuse/tree/develop/jfuse-linux-aarch64 |
| org.cryptomator | jfuse-linux-amd64 | 0.8.0 | jFUSE Linux x86_64 | not stated in this POM | not stated in this POM | https://github.com/cryptomator/jfuse/tree/develop/jfuse-linux-amd64 |
| org.cryptomator | jfuse-mac | 0.8.0 | jFUSE macOS | not stated in this POM | not stated in this POM | https://github.com/cryptomator/jfuse/tree/develop/jfuse-mac |
| org.cryptomator | jfuse-win | 0.8.0 | jFUSE Windows | not stated in this POM | not stated in this POM | https://github.com/cryptomator/jfuse/tree/develop/jfuse-win |
| org.cryptomator | siv-mode | 1.6.1 | SIV Mode | Sebastian Stenzel; cryptomator.org | MIT License (http://www.opensource.org/licenses/mit-license.php) | https://github.com/cryptomator/siv-mode |
| org.cryptomator | webdav-nio-adapter | 3.0.3 | WebDAV-NIO Adapter | Sebastian Stenzel; cryptomator.org | GNU Affero General Public License (AGPL) version 3.0 (https://www.gnu.org/licenses/agpl.txt) | https://github.com/cryptomator/webdav-nio-adapter |
| org.cryptomator | webdav-nio-adapter-servlet | 1.2.15 | WebDAV-NIO Adapter Servlet | Sebastian Stenzel; cryptomator.org | GNU Affero General Public License (AGPL) version 3.0 (https://www.gnu.org/licenses/agpl.txt) | https://github.com/cryptomator/webdav-nio-adapter-servlet |
| org.eclipse.jetty | jetty-http | 10.0.26 | Jetty :: Http Utility | not stated in this POM | not stated in this POM |  |
| org.eclipse.jetty | jetty-io | 10.0.26 | Jetty :: IO Utility | not stated in this POM | not stated in this POM |  |
| org.eclipse.jetty | jetty-security | 10.0.26 | Jetty :: Security | not stated in this POM | not stated in this POM |  |
| org.eclipse.jetty | jetty-server | 10.0.26 | Jetty :: Server Core | not stated in this POM | not stated in this POM |  |
| org.eclipse.jetty | jetty-servlet | 10.0.26 | Jetty :: Servlet Handling | not stated in this POM | not stated in this POM |  |
| org.eclipse.jetty | jetty-util | 10.0.26 | Jetty :: Utilities | not stated in this POM | not stated in this POM |  |
| org.eclipse.jetty.toolchain | jetty-servlet-api | 4.0.6 | Jetty :: Servlet API and Schemas for JPMS and OSGi | not stated in this POM | not stated in this POM |  |
| org.jspecify | jspecify | 1.0.0 | JSpecify annotations | Kevin Bourrillion | The Apache License, Version 2.0 (http://www.apache.org/licenses/LICENSE-2.0.txt) | http://jspecify.org/ |
| org.openjfx | javafx-base | 25.0.5 | javafx base | not stated in this POM | not stated in this POM | https://openjdk.java.net/projects/openjfx/ |
| org.openjfx | javafx-controls | 25.0.5 | javafx controls | not stated in this POM | not stated in this POM | https://openjdk.java.net/projects/openjfx/ |
| org.openjfx | javafx-fxml | 25.0.5 | javafx fxml | not stated in this POM | not stated in this POM | https://openjdk.java.net/projects/openjfx/ |
| org.openjfx | javafx-graphics | 25.0.5 | javafx graphics | not stated in this POM | not stated in this POM | https://openjdk.java.net/projects/openjfx/ |
| org.purejava | flatpak-update-portal | 1.1.2 | FlatpakUpdateAndRestart | Ralph Plawetzki | MIT License (https://opensource.org/licenses/MIT) | https://github.com/purejava/FlatpakUpdateAndRestart |
| org.purejava | kdewallet | 1.4.0 | kdewallet | Ralph Plawetzki | MIT License (https://opensource.org/licenses/MIT) | https://github.com/purejava/kdewallet |
| org.purejava | libappindicator-gtk3-java-minimal | 1.4.3 | libappindicator-gtk3-java-minimal | Ralph Plawetzki | MIT License (https://opensource.org/licenses/MIT) | https://github.com/purejava/appindicator-gtk3-java |
| org.purejava | secret-service | 1.3.2 | secret-service | Ralph Plawetzki | MIT License (https://opensource.org/licenses/MIT) | https://github.com/purejava/secret-service |
| org.slf4j | slf4j-api | 2.0.20 | SLF4J API Module | not stated in this POM | not stated in this POM | http://www.slf4j.org |

Artifacts: 62. POMs not found in the local cache: 0.
