package Lilo_Stico;
import robocode.*;
import robocode.util.Utils;
import java.awt.Color;

public class MegaFodaBot extends AdvancedRobot {
    
    int direcao = 1; // 1 pra frente, -1 pra tras

    public void run() {
        // solta arma e radar do chassi
        setAdjustRadarForGunTurn(true);
        setAdjustGunForRobotTurn(true);
        
        // cores zicas
        setColors(Color.black, Color.red, Color.black);

        while(true) {
            // gira radar sem parar ate achar
            if (getRadarTurnRemaining() == 0.0) {
                setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
            }
            execute(); // faz tudo rodar
        }
    }

    public void onScannedRobot(ScannedRobotEvent e) {
        // pega a posicao exata do inimigo
        double anguloAbsoluto = e.getBearingRadians() + getHeadingRadians();
        
        // calcula velocidade de lado dele
        double velLateral = e.getVelocity() * Math.sin(e.getHeadingRadians() - anguloAbsoluto);

        // trava o radar no cara 
        double giroRadar = Utils.normalRelativeAngle(anguloAbsoluto - getRadarHeadingRadians());
        setTurnRadarRightRadians(giroRadar * 2);

        // mira prevendo a ação do outro robo loko
        double giroArma = Utils.normalRelativeAngle(anguloAbsoluto - getGunHeadingRadians() + (velLateral * 2.0 / 11.0));
        setTurnGunRightRadians(giroArma);

        // anda de lado 
        setTurnRightRadians(Utils.normalRelativeAngle(e.getBearingRadians() + Math.PI/2 - direcao * 0.2));
        
        // anda distancias aleatorias
        setAhead(Math.random() * 200 * direcao);
        
        // 10% de chance de dar drible
        if (Math.random() > 0.9) {
            direcao = -direcao;
        }

        // atira forte se ta perto, fraco se ta longe
        setFire(Math.min(3, 400 / e.getDistance()));
    }

    public void onHitWall(HitWallEvent e) {
        // bateu na parede
        direcao = -direcao;
    }
}