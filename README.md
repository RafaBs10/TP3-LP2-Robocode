# Mahoraga: robô de batalha para Robocode
 
Trabalho prático "Robocode" de Lógica de Programação 2, CEFET MG, Campus Contagem. Professor: Alisson Rodrigo dos Santos.
 
## Autores
 
* Luan Henrique Neves Miranda
* Miguel Silva Rodrigues
* Rafael Borges Silva
## Sobre
 
Mahoraga é um robô que estende `AdvancedRobot` e usa uma máquina de estados finitos com dois estados: `EstadoTorneio` (Etapa 2) e `EstadoReconhecimento` (Etapa 1, ativado ao detectar `lp2.alisson`). É um MiniBot (até 1499 bytes) e guarda todos os dados apenas em memória.
 
## Estratégias
 
* Movimentação por risco mínimo
* Priorização de alvos
* Mira preditiva
* Potência de tiro conforme a distância
* Esquiva por variação de energia do adversário
## Como executar
 
Requisitos: Java 25 e Robocode.
 
1. Compile o robô com o `robocode.jar` no classpath.
2. Coloque as classes na pasta de robôs do Robocode, no pacote `lp2.6`.
3. Crie uma batalha no Robocode e selecione `Mahoraga`.
## Relatório
 
O relatório técnico completo está em [Relatório _TP3.pdf](Relat%C3%B3rio%20_TP3.pdf).