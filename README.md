# Telefone Maluco

Telefone sem fio desenhado, para 3 a 6 pessoas em um único AYN Thor. Um joga por vez e passa o console.

![Telas do jogo](telas.png)

## Baixar
**[TelefoneMaluco-1.0.apk](https://github.com/luisheyrick/telefone-maluco/raw/main/download/TelefoneMaluco-1.0.apk)** (Android 9 ou mais novo)

Abra o arquivo no Thor e permita a instalação de fontes desconhecidas.

## Como jogar

1. Escolha uma frase (ou escreva a sua) e desenhe na tela de baixo.
2. Passe. O próximo vê só o desenho e escreve o que acha que é.
3. O seguinte desenha essa frase nova, e assim por diante.
4. No final, juntem todos para ver as histórias na tela de cima e votem no melhor desenho.

**Completa:** cada jogador começa uma história. **Rápida:** uma história só, uma vez para cada.

| Botão | Ação |
|---|---|
| A ou START | Botão principal da tela |
| B | Desfazer, apagar ou voltar |
| L1 / R1 | Cor |
| L2 / R2 | Espessura |
| X / Y | Balde / borracha |
| SELECT | Trocar as telas de lugar |

A partida é salva quando o app sai da tela.

Gerar: `gradle assembleRelease`. Testar: `gradle testReleaseUnitTest`; `tools/Preview.java` joga partidas inteiras sem Android.
A chave de assinatura não faz parte do código: coloque o `.jks` e o `keystore.properties` na raiz.
