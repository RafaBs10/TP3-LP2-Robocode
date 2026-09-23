package lp2.g10;

import robocode.*;
import robocode.util.Utils;
import java.util.HashMap;

import lp2.g10.Mahoraga.EstrategiaMovimentacao;

class Inimigo {
    String nome;
    double x, y, energia, h, v;
    long time;

}

public class Mahoraga extends AdvancedRobot {
    HashMap<String, Inimigo> inimigos = new HashMap<>();
    double dx, dy;
    private final EstrategiaMovimentacao movimentacao = new EstrategiaMovimentacao();
    private final EstrategiaAtaque ataque = new EstrategiaAtaque()

    public void run() {
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        dx = getX();
        dy = getY();

        while (true) {
            execute();
        }
    }



public void irPara(double x, double y) {
    double distancia = Math.hypot(x - getX(), y - getY());
    double angulo = Utils.normalRelativeAngle(
        Math.atan2(x - getX(), y - getY()) - getHeadingRadians()
    );
    double direcao = 1;
    if (Math.abs(angulo) > Math.PI / 2) {
        angulo = Utils.normalRelativeAngle(angulo + Math.PI);
        direcao = -1;
    }
    setTurnRightRadians(angulo);
    setMaxVelocity(Math.abs(angulo) > 0.7 ? 4 : 8);
    setAhead(distancia * direcao);
}


private double calcularRisco(double x, double y) {
    double risco = 0;
    for (Inimigo e : inimigos.values()) {
        double ex = x - e.x;
        double ey = y - e.y;
        risco += e.energia / Math.max(1, ex * ex + ey * ey);
    }
    return risco;
}



private void escolherDestino() {
    double menorRisco = Double.POSITIVE_INFINITY;
    for (int i = 0; i < 60; i++) {
        double x = 90 + Math.random() * (getBattleFieldWidth() - 180);
        double y = 90 + Math.random() * (getBattleFieldHeight() - 180);
        double risco = calcularRisco(x, y);
        if (risco < menorRisco) {
            menorRisco = risco;
            dx = x;
            dy = y;
        }
    }
}


class EstrategiaMovimentacao {
    void executar() {
        if (getTime() % 16 == 0 || Math.hypot(getX() - dx, getY() - dy) < 25) {
            escolherDestino();
        }
        irPara(dx, dy);
    }
}




class EstrategiaAtaque {
    Inimigo selecionarAlvo() {
        Inimigo alvo = null;
        double menorValor = Double.POSITIVE_INFINITY;
        for (Inimigo e : inimigos.values()) {
            double valor = Math.hypot(getX() - e.x, getY() - e.y) + e.energia * 2;
            if (valor < menorValor) {
                menorValor = valor;
                alvo = e;
            }
        }
        return alvo;
    }
}
}