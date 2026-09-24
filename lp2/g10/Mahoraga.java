package lp2.g10;

import robocode.*;
import robocode.util.Utils;
import java.util.HashMap;

class Inimigo {
    String nome;
    double x;
    double y;
    double energia;
    double anguloAtual;
    double velocidadeAtual;
    long tempoUltimaAtualizacao;
}

public class Mahoraga extends AdvancedRobot {
    HashMap<String, Inimigo> inimigos = new HashMap<>();

    // Variáveis que dizem para onde o robô quer ir
    double destinoX;
    double destinoY;

    boolean etapa1 = false;

    Estado estado = new EstadoTorneio();

    public void run() {
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        destinoX = getX();
        destinoY = getY();
        setTurnRadarRight(99999);

        while (true) {
            estado = estado.executar(this);
            execute();
        }
    }

    public double irPara(double x, double y) {
        // Teorema de pitágoras
        double distancia = Math.hypot(x - getX(), y - getY());

        double anguloDeGiro = Utils.normalRelativeAngle(Math.atan2(x - getX(), y - getY()) - getHeadingRadians());
        double direcaoFrenteTras = 1; // 1 é para frente, -1 é marcha ré

        // Se precisar virar mais que 90 graus, é melhor ir de marcha ré
        if (Math.abs(anguloDeGiro) > (Math.PI / 2)) {
            anguloDeGiro = Utils.normalRelativeAngle(anguloDeGiro + Math.PI);
            direcaoFrenteTras = -1;
        }

        setTurnRightRadians(anguloDeGiro);

        // Se a curva for muito fechada, ele diminui a velocidade para não derrapar
        // 8 é a velocidade máxima
        setMaxVelocity(Math.abs(anguloDeGiro) > 0.7 ? 4 : 8);

        setAhead(distancia * direcaoFrenteTras);
        return distancia;
    }

    double calcularRisco(double x, double y) {
        double risco = 0;
        for (Inimigo inimigo : inimigos.values()) {
            // Math.max evita que divida por zero se ele estiver grudado no inimigo
            risco += (inimigo.energia
                    / Math.max(1, ((x - inimigo.x) * (x - inimigo.x)) + ((y - inimigo.y) * (y - inimigo.y))));
        }
        return risco;
    }

    void escolherDestino() {
        double menorRiscoEncontrado = 9999999;

        // Colocando as variáveis fora do for para não gastar bytes 60 vezes
        double espacoLivreX = getBattleFieldWidth() - 180;
        double espacoLivreY = getBattleFieldHeight() - 180;

        for (int i = 0; i < 60; i++) {
            // Sorteia dentro de uma margem segura pra não bater nas paredes
            double sorteioX = 90 + (Math.random() * espacoLivreX);
            double sorteioY = 90 + (Math.random() * espacoLivreY);

            double riscoDestePonto = calcularRisco(sorteioX, sorteioY);

            if (riscoDestePonto < menorRiscoEncontrado) {
                menorRiscoEncontrado = riscoDestePonto;
                destinoX = sorteioX;
                destinoY = sorteioY;
            }
        }
    }

    Inimigo selecionarAlvo() {
        Inimigo alvoSelecionado = null;
        double menorCustoBeneficio = 9999999;

        for (Inimigo inimigo : inimigos.values()) {
            // Teorema de pitágoras
            double calculoDoPeso = Math.hypot(getX() - inimigo.x, getY() - inimigo.y) + (inimigo.energia * 2);

            if (calculoDoPeso < menorCustoBeneficio) {
                menorCustoBeneficio = calculoDoPeso;
                alvoSelecionado = inimigo;
            }
        }
        return alvoSelecionado;
    }

    double mirar(Inimigo alvo, double potencia) {
        double posFuturaX = alvo.x;
        double posFuturaY = alvo.y;

        double velInimigoEixoX = Math.sin(alvo.anguloAtual) * alvo.velocidadeAtual;
        double velInimigoEixoY = Math.cos(alvo.anguloAtual) * alvo.velocidadeAtual;

        double velocidadeDoMeuTiro = 20 - (3 * potencia);
        double tempoProjetado = alvo.tempoUltimaAtualizacao - getTime();

        while (true) {
            tempoProjetado++;

            posFuturaX += velInimigoEixoX;
            posFuturaY += velInimigoEixoY;

            // Teorema de pitágoras
            if ((tempoProjetado * velocidadeDoMeuTiro) >= Math.hypot(posFuturaX - getX(), posFuturaY - getY())) {
                break;
            }
        }

        // Impede a mira de apontar para lugares fora do mapa
        posFuturaX = Math.max(18, Math.min(getBattleFieldWidth() - 18, posFuturaX));
        posFuturaY = Math.max(18, Math.min(getBattleFieldHeight() - 18, posFuturaY));

        double quantoPrecisaVirar = Utils
                .normalRelativeAngle(Math.atan2(posFuturaX - getX(), posFuturaY - getY()) - getGunHeadingRadians());

        setTurnGunRightRadians(quantoPrecisaVirar);
        return quantoPrecisaVirar;
    }

    public void atirar(Inimigo alvo) {
        if (alvo == null) {
            return;
        }

        // Teorema de pitágoras
        double distancia = Math.max(1, Math.hypot(getX() - alvo.x, getY() - alvo.y));
        double potencia = Math.min(3, Math.min(600 / distancia, getEnergy() / 6));

        if (potencia < 0.1) {
            return;
        }

        double anguloRestante = mirar(alvo, potencia);

        if (getGunHeat() == 0 && Math.abs(anguloRestante) < (18 / distancia)) {
            setFire(potencia);
        }
    }

    public void onScannedRobot(ScannedRobotEvent e) {
        if (e.isSentryRobot()) {
            return;
        }

        Inimigo inimigo = inimigos.get(e.getName());
        if (inimigo == null) {
            inimigo = new Inimigo();
            inimigo.nome = e.getName();
            inimigos.put(inimigo.nome, inimigo);
        }

        if (etapa1 == false && inimigo.nome.toLowerCase().contains("lp2.alisson")) {
            etapa1 = true;
            estado = new EstadoReconhecimento(this);
        }

        double anguloTotal = getHeadingRadians() + e.getBearingRadians();

        // Seno e Cosseno para achar a coordenada X e Y exata do inimigo no mapa
        // Salva os novos dados que o radar obteve do inimigo
        inimigo.x = getX() + (Math.sin(anguloTotal) * e.getDistance());
        inimigo.y = getY() + (Math.cos(anguloTotal) * e.getDistance());
        inimigo.energia = e.getEnergy();
        inimigo.anguloAtual = e.getHeadingRadians();
        inimigo.velocidadeAtual = e.getVelocity();
        inimigo.tempoUltimaAtualizacao = getTime();

        // Lógica de desvio Verifica se o inimigo perdeu energia de tiro
        double energiaPerdidaPeloInimigo = inimigo.energia - e.getEnergy();
        if (estado instanceof EstadoTorneio && energiaPerdidaPeloInimigo > 0 && energiaPerdidaPeloInimigo <= 3) {
            destinoX = getX();
            destinoY = getY();
        }
    }

    public void onRobotDeath(RobotDeathEvent e) {
        inimigos.remove(e.getName());
    }
}

interface Estado {
    Estado executar(Mahoraga r);
}

class EstadoTorneio implements Estado {
    public Estado executar(Mahoraga r) {
        r.atirar(r.selecionarAlvo());

        // Teorema de pitágoras
        // Se já se passaram 16 turnos, ou se chegou a menos de 25 pixels do alvo,
        // sorteia novo caminho
        if (r.getTime() % 16 == 0 || Math.hypot(r.getX() - r.destinoX, r.getY() - r.destinoY) < 25) {
            r.escolherDestino();
        }
        r.irPara(r.destinoX, r.destinoY);

        return this;
    }
}

class EstadoReconhecimento implements Estado {
    int passo = 1;
    int cantoAtual = -1;

    EstadoReconhecimento(Mahoraga r) {
        if (r.getX() < r.getBattleFieldWidth() / 2) {
            // Lado Esquerdo
            cantoAtual = (r.getY() < r.getBattleFieldHeight() / 2) ? 0 : 3; // Baixo : Cima
        } else {
            // Lado Direito
            cantoAtual = (r.getY() < r.getBattleFieldHeight() / 2) ? 1 : 2; // Baixo : Cima
        }
    }

    public Estado executar(Mahoraga r) {
        r.setTurnRadarRight(99999);

        double margem = 90;
        double direitaDoMapa = r.getBattleFieldWidth() - margem;
        double topoDoMapa = r.getBattleFieldHeight() - margem;

        if (passo < 6) {

            // Vai para a direita ou esquerda / topo ou baixo
            double irParaCoordenadaX = (cantoAtual == 1 || cantoAtual == 2) ? direitaDoMapa : margem;
            double irParaCoordenadaY = (cantoAtual == 2 || cantoAtual == 3) ? topoDoMapa : margem;

            if (r.irPara(irParaCoordenadaX, irParaCoordenadaY) < 25) {
                cantoAtual = (cantoAtual + 1) % 4;
                passo++;
            }

        } else if (passo == 6) {
            if (r.irPara((direitaDoMapa + margem) / 2, (topoDoMapa + margem) / 2) < 25) {
                passo++;
            }
        } else {
            Inimigo alisson = null;
            for (Inimigo inimigo : r.inimigos.values()) {
                if (inimigo.nome.toLowerCase().contains("alisson")) {
                    alisson = inimigo;
                    break;
                }
            }

            if (alisson != null) {
                r.atirar(alisson);
                r.irPara(alisson.x, alisson.y); // Segue ele sem dó
            }
        }

        return this;
    }
}