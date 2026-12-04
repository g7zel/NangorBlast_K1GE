.PHONY: build run gui run-slow gui-slow run-easy gui-easy test package clean help

help:
	@echo "make build   - compile"
	@echo "make run      - jalankan game (CLI)"
	@echo "make gui      - jalankan GUI placeholder"
	@echo "make run-slow - CLI, kecepatan musuh 0.5x (testing)"
	@echo "make gui-slow - GUI, kecepatan musuh 0.5x (testing)"
	@echo "make run-easy - CLI, musuh 0.5x, hatchling 0.25x, nyawa unlimited, fuse 2x"
	@echo "make gui-easy - GUI, musuh 0.5x, hatchling 0.25x, nyawa unlimited, fuse 2x"
	@echo "make test     - jalankan unit test"
	@echo "make package  - buat target/nangor-blast.jar"
	@echo "make clean    - hapus hasil build"

build:
	mvn -q compile

run: package
	java -jar target/nangor-blast.jar

gui: package
	java -jar target/nangor-blast.jar --gui

run-slow: package
	java -Dnangor.enemySpeedMultiplier=0.5 -jar target/nangor-blast.jar

gui-slow: package
	java -Dnangor.enemySpeedMultiplier=0.5 -jar target/nangor-blast.jar --gui

run-easy: package
	java -Dnangor.enemySpeedMultiplier=0.5 -Dnangor.hatchlingSpeedMultiplier=0.5 -Dnangor.unlimitedLives=true -Dnangor.fuseScale=2.0 -Dnangor.maxHatchlings=2 -jar target/nangor-blast.jar

gui-easy: package
	java -Dnangor.enemySpeedMultiplier=0.5 -Dnangor.hatchlingSpeedMultiplier=0.5 -Dnangor.unlimitedLives=true -Dnangor.fuseScale=2.0 -Dnangor.maxHatchlings=2 -jar target/nangor-blast.jar --gui

test:
	mvn -q test

package:
	mvn -q -DskipTests package

clean:
	mvn -q clean
