.PHONY: build run run-gui test package clean

build:
	mvn compile

test:
	mvn test

run:
	mvn compile exec:java -Dexec.mainClass="com.nangorblast.Main"

run-gui:
	mvn compile exec:exec -Dexec.executable='$${java.home}/bin/java' -Dexec.args="-cp %classpath com.nangorblast.Main --gui"

package:
	mvn package

clean:
	mvn clean
