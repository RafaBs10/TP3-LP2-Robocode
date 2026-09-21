package lp2.g10;
import robocode.*;

public class Mahoraga extends AdvancedRobot {

    private int estadoAtual = 0;

    public void run() {
        while (true) {
            executarEstado();
            execute();
        }
    }

    // toda a logica de estados junta num metodo so
    private void executarEstado() {
        if (estadoAtual == 0) {
            localizaParede();
        } else if (estadoAtual == 1) {
            irAParede();
        } else if (estadoAtual == 2) {
            fugirBoardes();
        } else if (estadoAtual == 3) {
            darVolta();
        } else if (estadoAtual == 4) {
            vaiCentro();
        } else if (estadoAtual == 5) {
            localizaAlvo();
        } else if (estadoAtual == 6) {
            atacaAlvo();
        }
    }

	//robocode chama toda vez q tem um robo no radar
    public void onScannedRobot(ScannedRobotEvent evento) {
        if (evento.getName().equals("lp2.alisson") && estadoAtual == 0) {
            estadoAtual = 1;
        }
    }

	//metodos pra implementar
    private void localizaParede() { }
    private void irAParede() { }
    private void fugirBoardes() { }
    private void darVolta() { }
    private void vaiCentro() { }
    private void localizaAlvo() { }
    private void atacaAlvo() { }

}