# RideLink

RideLink is a carpooling matching app (group school project) that helps commuters share rides to similar destinations, reducing emissions and cost.

## Setup

Prerequisites:

- JDK 11 or newer installed and on your PATH
- Maven 3.6+ installed (mvn available)
- Internet access so Maven can download dependencies
- On Linux: GTK runtime (e.g. libgtk-3-0) so JavaFX can open windows

Quick checks:

```bash
java -version
mvn -v
```

Notes:

- The Maven command above will download the correct OpenJFX libraries (platform-specific) and run the app via the javafx-maven-plugin.
- If you run from an IDE you may need to configure the module-path or point the IDE to a JavaFX SDK; the provided Maven setup covers command-line development.

## To Run

```bash
git clone https://github.com/<your-username>/ridelink-gui.git
cd ridelink-gui
mvn clean javafx:run
```