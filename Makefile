.PHONY: build run test package clean

build:
	mvn compile

test:
	mvn test

run:
	mvn exec:java -Dexec.mainClass="com.nangorblast.Main"

package:
	mvn package

clean:
	mvn clean
