---
name: gerar-instalador
description: Gera o instalador/pacote nativo do Gerenciador de Eventos com jpackage (deb, rpm, app-image, msi, exe, dmg) e verifica que ele roda sem depender dos caminhos de desenvolvimento.
---

# Skill: gerar instalador

## Pré-condições
- JDK 17+ com `jpackage` (`jpackage --version`).
- Linux `deb`: `dpkg-deb` e `fakeroot`; `rpm`: `rpmbuild`. Windows `msi`/`exe`: WiX Toolset 3. macOS `dmg`: Xcode CLT.
- O pacote é gerado para o sistema em que o comando roda (jpackage não faz compilação cruzada).

## Comandos
```bash
mvn -B -Pinstaller package -DskipTests                       # app-image (pasta executável, qualquer SO)
mvn -B -Pinstaller package -DskipTests -Djpackage.type=deb   # Linux .deb
mvn -B -Pinstaller package -DskipTests -Djpackage.type=msi   # Windows .msi (ícone .ico automático)
mvn -B -Pinstaller package -DskipTests -Djpackage.type=dmg   # macOS .dmg (ícone .icns automático)
```
Saída em `target/instalador/`. O runtime Java é embutido (não precisa de Java instalado no destino).

## Critérios de sucesso
- Pacote criado sem erros; o aplicativo instalado abre a tela de login com o ícone próprio.
- Dados ficam em `~/.gerenciador-eventos` (nunca na pasta de instalação ou no diretório do projeto).

## Verificação
```bash
# app-image no Linux, sem display real:
EVENTOS_DATA_DIR=$(mktemp -d) xvfb-run -a target/instalador/GerenciadorEventos/bin/GerenciadorEventos &
sleep 8; ls "$EVENTOS_DATA_DIR"   # deve conter eventos.db e logs/
# .deb: dpkg-deb -c target/instalador/*.deb | head
```

## Diagnóstico
- `jpackage: command not found` → JDK sem jpackage (use um JDK completo, não JRE).
- Erro de WiX/fakeroot → instale a ferramenta da plataforma ou gere `app-image`.
- App abre e fecha → veja `~/.gerenciador-eventos/logs/gerenciador-eventos.log`.
