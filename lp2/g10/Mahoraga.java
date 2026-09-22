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

    public void run() {
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        dx = getX();
        dy = getY();

        while (true) {
            execute();
        }
    }
}