package lp2.g10;

import robocode.*;
import robocode.util.Utils;
import java.util.HashMap;

class Inimigo {
    String nome;
    double x, y, energia, h, v;
    long time;

}

public class Mahoraga extends AdvancedRobot {
    HashMap<String, Inimigo> inimigos = new HashMap<>();
    double dx, dy;
    boolean etapa1 = false;
    EstrategiaMovimentacao movimentacao = new EstrategiaMovimentacao();
    EstrategiaAtaque ataque = new EstrategiaAtaque();
    Estado estado = new EstadoTorneio();

    public void run() {
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        dx = getX();
        dy = getY();

        setTurnRadarRightRadians(Double.POSITIVE_INFINITY);

        while (true) {
            estado = estado.executar(this);
            execute();
        }
    }

    public double irPara(double x, double y) {
        double distancia = Math.hypot(x - getX(), y - getY());
        double angulo = Utils.normalRelativeAngle(
                Math.atan2(x - getX(), y - getY()) - getHeadingRadians());
        double direcao = 1;
        if (Math.abs(angulo) > Math.PI / 2) {
            angulo = Utils.normalRelativeAngle(angulo + Math.PI);
            direcao = -1;
        }
        setTurnRightRadians(angulo);
        setMaxVelocity(Math.abs(angulo) > 0.7 ? 4 : 8);
        setAhead(distancia * direcao);
        return distancia;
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

    public void onScannedRobot(ScannedRobotEvent e) {
        if (e.isSentryRobot())
            return;

        Inimigo inimigo = inimigos.get(e.getName());
        if (inimigo == null) {
            inimigo = new Inimigo();
            inimigo.nome = e.getName();
            inimigos.put(inimigo.nome, inimigo);
        }

        if (!etapa1 && inimigo.nome.toLowerCase().contains("alisson")) {
            etapa1 = true;
            estado = new EstadoReconhecimento(this);
        }

        double distancia = e.getDistance();
        double angulo = getHeadingRadians() + e.getBearingRadians();
        double posX = getX() + Math.sin(angulo) * distancia;
        double posY = getY() + Math.cos(angulo) * distancia;

        double drop = inimigo.energia - e.getEnergy();
        if (estado instanceof EstadoTorneio && drop > 0 && drop <= 3) {
            dx = getX();
            dy = getY();
        }

        inimigo.x = posX;
        inimigo.y = posY;
        inimigo.energia = e.getEnergy();
        inimigo.h = e.getHeadingRadians();
        inimigo.v = e.getVelocity();
        inimigo.time = getTime();
    }

    public void onRobotDeath(RobotDeathEvent e) {
        inimigos.remove(e.getName());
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

        private double mirar(Inimigo alvo, double potencia) {
            double px = alvo.x, py = alvo.y;
            double vx = Math.sin(alvo.h) * alvo.v;
            double vy = Math.cos(alvo.h) * alvo.v;
            double velocidadeTiro = 20 - 3 * potencia;
            double tempo = alvo.time - getTime();

            while (++tempo * velocidadeTiro < Math.hypot(getX() - px, getY() - py)) {
                px += vx;
                py += vy;
            }

            px = Math.max(18, Math.min(getBattleFieldWidth() - 18, px));
            py = Math.max(18, Math.min(getBattleFieldHeight() - 18, py));

            double angulo = Utils.normalRelativeAngle(
                    Math.atan2(px - getX(), py - getY()) - getGunHeadingRadians());
            setTurnGunRightRadians(angulo);
            return angulo;
        }

        public void atirar(Inimigo alvo) {
            if (alvo == null)
                return;

            double distancia = Math.max(1, Math.hypot(getX() - alvo.x, getY() - alvo.y));
            double potencia = Math.min(3, Math.min(600 / distancia, getEnergy() / 6));

            if (potencia < Rules.MIN_BULLET_POWER)
                return;

            double angulo = mirar(alvo, potencia);
            if (getGunHeat() == 0 && Math.abs(angulo) < 18 / distancia) {
                setFire(potencia);
            }
        }

        void executar() {
            Inimigo alvo = selecionarAlvo();
            atirar(alvo);
        }

    }

}

class Estado {
    Estado executar(Mahoraga r) {
        return this;
    }
}

class EstadoTorneio extends Estado {
    Estado executar(Mahoraga r) {
        r.ataque.executar();
        r.movimentacao.executar();
        return this;
    }
}

class EstadoReconhecimento extends Estado {
    int passo = 1;
    int vertice;

    EstadoReconhecimento(Mahoraga r) {
        int dirX = r.getX() < r.getBattleFieldWidth() / 2 ? 0 : 1;
        vertice = r.getY() < r.getBattleFieldHeight() / 2 ? dirX : 3 - dirX;
    }

    Estado executar(Mahoraga r) {
        r.setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
        double m = 90;
        double w = r.getBattleFieldWidth() - m;
        double h = r.getBattleFieldHeight() - m;

        if (passo < 6) {
            double cx = (vertice == 1 || vertice == 2) ? w : m;
            double cy = (vertice >= 2) ? h : m;
            if (r.irPara(cx, cy) < 25) {
                vertice = (vertice + 1) % 4;
                passo++;
            }
        } else if (passo == 6) {
            if (r.irPara((w + m) / 2, (h + m) / 2) < 25) {
                passo++;
            }
        } else {
            Inimigo alisson = null;
            for (Inimigo i : r.inimigos.values()) {
                if (i.nome.toLowerCase().contains("alisson")) {
                    alisson = i;
                    break;
                }
            }
            if (alisson != null) {
                r.ataque.atirar(alisson);
                r.irPara(alisson.x, alisson.y);
            }
        }
        return this;
    }
}