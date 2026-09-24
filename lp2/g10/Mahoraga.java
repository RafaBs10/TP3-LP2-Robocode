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

    EstrategiaMovimentacao movimentacao = new EstrategiaMovimentacao();
    EstrategiaAtaque ataque = new EstrategiaAtaque();
    Estado estado = new EstadoTorneio();

    public double calcularDistancia(double x1, double y1, double x2, double y2) {
        double diferencaX = x1 - x2;
        double diferencaY = y1 - y2;
        // Teorema de pitágoras
        return Math.sqrt((diferencaX * diferencaX) + (diferencaY * diferencaY));
    }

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
        double distancia = calcularDistancia(getX(), getY(), x, y);

        double anguloParaDestino = Math.atan2(x - getX(), y - getY());
        double anguloDeGiro = Utils.normalRelativeAngle(anguloParaDestino - getHeadingRadians());

        double direcaoFrenteTras = 1; // 1 é para frente, -1 é marcha ré

        // Se precisar virar mais que 90 graus, é melhor ir de marcha ré
        if (Math.abs(anguloDeGiro) > (Math.PI / 2)) {
            anguloDeGiro = Utils.normalRelativeAngle(anguloDeGiro + Math.PI);
            direcaoFrenteTras = -1;
        }

        setTurnRightRadians(anguloDeGiro);

        // Se a curva for muito fechada, ele diminui a velocidade para
        // não derrapar
        if (Math.abs(anguloDeGiro) > 0.7) {
            setMaxVelocity(4);
        } else {
            setMaxVelocity(8);
        }
        setAhead(distancia * direcaoFrenteTras);
        return distancia;
    }

    private double calcularRisco(double x, double y) {
        double risco = 0;
        for (Inimigo inimigo : inimigos.values()) {
            double distanciaX = x - inimigo.x;
            double distanciaY = y - inimigo.y;
            double somaDistancias = (distanciaX * distanciaX) + (distanciaY * distanciaY);

            // Math.max evita que divida por zero se ele estiver grudado no inimigo
            risco = risco + (inimigo.energia / Math.max(1, somaDistancias));
        }
        return risco;
    }

    private void escolherDestino() {
        double menorRiscoEncontrado = 9999999;

        for (int i = 0; i < 60; i++) {
            // Sorteia dentro de uma margem segura pra não bater nas paredes
            double espacoLivreX = getBattleFieldWidth() - 180;
            double espacoLivreY = getBattleFieldHeight() - 180;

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

        if (etapa1 == false && inimigo.nome.toLowerCase().contains("alisson")) {
            etapa1 = true;
            estado = new EstadoReconhecimento(this);
        }

        double distancia = e.getDistance();
        double anguloTotal = getHeadingRadians() + e.getBearingRadians();

        // Seno e Cosseno para achar a coordenada X e Y exata do inimigo no mapa
        double posicaoInimigoX = getX() + (Math.sin(anguloTotal) * distancia);
        double posicaoInimigoY = getY() + (Math.cos(anguloTotal) * distancia);

        // Lógica de desvio Verifica se o inimigo perdeu energia de tiro
        double energiaPerdidaPeloInimigo = inimigo.energia - e.getEnergy();
        if (estado instanceof EstadoTorneio && energiaPerdidaPeloInimigo > 0 && energiaPerdidaPeloInimigo <= 3) {
            destinoX = getX();
            destinoY = getY();
        }

        // Salva os novos dados que o radar obteve do inimigo
        inimigo.x = posicaoInimigoX;
        inimigo.y = posicaoInimigoY;
        inimigo.energia = e.getEnergy();
        inimigo.anguloAtual = e.getHeadingRadians();
        inimigo.velocidadeAtual = e.getVelocity();
        inimigo.tempoUltimaAtualizacao = getTime();
    }

    public void onRobotDeath(RobotDeathEvent e) {
        inimigos.remove(e.getName());
    }

    class EstrategiaMovimentacao {
        void executar() {
            double distanciaProDestino = calcularDistancia(getX(), getY(), destinoX, destinoY);

            // Se já se passaram 16 turnos, ou se chegou a menos de 25 pixels do alvo,
            // sorteia novo caminho
            if (getTime() % 16 == 0 || distanciaProDestino < 25) {
                escolherDestino();
            }
            irPara(destinoX, destinoY);
        }
    }

    class EstrategiaAtaque {
        Inimigo selecionarAlvo() {
            Inimigo alvoSelecionado = null;
            double menorCustoBeneficio = 9999999;

            for (Inimigo inimigo : inimigos.values()) {
                double distancia = calcularDistancia(getX(), getY(), inimigo.x, inimigo.y);
                double calculoDoPeso = distancia + (inimigo.energia * 2);

                if (calculoDoPeso < menorCustoBeneficio) {
                    menorCustoBeneficio = calculoDoPeso;
                    alvoSelecionado = inimigo;
                }
            }
            return alvoSelecionado;
        }

        private double mirar(Inimigo alvo, double potencia) {
            double posFuturaX = alvo.x;
            double posFuturaY = alvo.y;

            double velInimigoEixoX = Math.sin(alvo.anguloAtual) * alvo.velocidadeAtual;
            double velInimigoEixoY = Math.cos(alvo.anguloAtual) * alvo.velocidadeAtual;

            double velocidadeDoMeuTiro = 20 - (3 * potencia);
            double tempoProjetado = alvo.tempoUltimaAtualizacao - getTime();

            while (true) {
                tempoProjetado++;

                posFuturaX = posFuturaX + velInimigoEixoX;
                posFuturaY = posFuturaY + velInimigoEixoY;

                double distanciaQueTiroPercorreu = tempoProjetado * velocidadeDoMeuTiro;
                double distanciaDoRoboAteFuturo = calcularDistancia(getX(), getY(), posFuturaX, posFuturaY);

                if (distanciaQueTiroPercorreu >= distanciaDoRoboAteFuturo) {
                    break;
                }
            }

            // Impede a mira de apontar para lugares fora do mapa
            posFuturaX = Math.max(18, Math.min(getBattleFieldWidth() - 18, posFuturaX));
            posFuturaY = Math.max(18, Math.min(getBattleFieldHeight() - 18, posFuturaY));

            double anguloParaFuturo = Math.atan2(posFuturaX - getX(), posFuturaY - getY());
            double quantoPrecisaVirar = Utils.normalRelativeAngle(anguloParaFuturo - getGunHeadingRadians());

            setTurnGunRightRadians(quantoPrecisaVirar);
            return quantoPrecisaVirar;
        }

        public void atirar(Inimigo alvo) {
            if (alvo == null) {
                return;
            }

            double distancia = Math.max(1, calcularDistancia(getX(), getY(), alvo.x, alvo.y));

            double potencia = Math.min(3, Math.min(600 / distancia, getEnergy() / 6));

            if (potencia < Rules.MIN_BULLET_POWER) {
                return;
            }

            double anguloRestante = mirar(alvo, potencia);

            if (getGunHeat() == 0 && Math.abs(anguloRestante) < (18 / distancia)) {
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
    int cantoAtual = -1;

    EstadoReconhecimento(Mahoraga r) {

        if (r.getX() < r.getBattleFieldWidth() / 2) {
            // Lado Esquerdo
            if (r.getY() < r.getBattleFieldHeight() / 2) {
                cantoAtual = 0; // Baixo
            } else {
                cantoAtual = 3; // Cima
            }
        } else {
            // Lado Direito
            if (r.getY() < r.getBattleFieldHeight() / 2) {
                cantoAtual = 1; // Baixo
            } else {
                cantoAtual = 2; // Cima
            }
        }
    }

    Estado executar(Mahoraga r) {
        r.setTurnRadarRight(99999);

        double margem = 90;
        double direitaDoMapa = r.getBattleFieldWidth() - margem;
        double topoDoMapa = r.getBattleFieldHeight() - margem;

        if (passo < 6) {

            double irParaCoordenadaX;
            if (cantoAtual == 1 || cantoAtual == 2) {
                irParaCoordenadaX = direitaDoMapa; // Vai para a direita
            } else {
                irParaCoordenadaX = margem; // Vai para a esquerda
            }

            double irParaCoordenadaY;
            if (cantoAtual == 2 || cantoAtual == 3) {
                irParaCoordenadaY = topoDoMapa; // Vai para o topo
            } else {
                irParaCoordenadaY = margem; // Vai para baixo
            }

            double distanciaFaltando = r.irPara(irParaCoordenadaX, irParaCoordenadaY);

            if (distanciaFaltando < 25) {
                cantoAtual = (cantoAtual + 1) % 4;
                passo++;
            }

        } else if (passo == 6) {
            double meioDoMapaX = (direitaDoMapa + margem) / 2;
            double meioDoMapaY = (topoDoMapa + margem) / 2;

            double distanciaFaltando = r.irPara(meioDoMapaX, meioDoMapaY);
            if (distanciaFaltando < 25) {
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
                r.ataque.atirar(alisson);
                r.irPara(alisson.x, alisson.y); // Segue ele sem dó
            }
        }

        return this;
    }
}