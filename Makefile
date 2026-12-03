# Makefile do Cinema POO.
# Compila com javac (Java 17+) para a pasta out/ e oferece atalhos de execução/testes.

JAVAC  ?= javac
JAVA   ?= java
OUT     = out
JFLAGS  = -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8
SRC     = $(shell find src -name '*.java')
TESTES  = $(shell find tests -name '*.java')

.PHONY: help build run test smoke demo clean

help:
	@echo "Alvos disponíveis:"
	@echo "  make build  - compila o projeto em out/"
	@echo "  make run    - compila e inicia a aplicação (menu no terminal)"
	@echo "  make test   - roda os testes de regras de negócio"
	@echo "  make smoke  - E2E da apresentação (roda o roteiro e confere os marcos)"
	@echo "  make demo   - executa o roteiro da apresentação (saída no terminal)"
	@echo "  make clean  - apaga dados salvos e classes compiladas"

build:
	@mkdir -p $(OUT)
	$(JAVAC) -encoding UTF-8 -d $(OUT) $(SRC)

run: build
	$(JAVA) $(JFLAGS) -cp $(OUT) cinema.Main

test: build
	$(JAVAC) -encoding UTF-8 -cp $(OUT) -d $(OUT) $(TESTES)
	$(JAVA) $(JFLAGS) -cp $(OUT) cinema.TesteRegras

smoke: build
	bash scripts/smoke_demo.sh

demo: build
	@rm -rf /tmp/cinema-demo
	CINEMA_DADOS=/tmp/cinema-demo CINEMA_AGORA=10:00 CINEMA_OFERTA=sempre \
		$(JAVA) $(JFLAGS) -cp $(OUT) cinema.Main < scripts/demo_inputs.txt
	@rm -rf /tmp/cinema-demo

clean:
	rm -rf $(OUT) data/*.txt data/*.tmp
