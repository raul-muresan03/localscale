package ro.raul.scale;

public class Measurement {
    public long localId;
    public long nativeId;
    public long profileId;
    public long nativeRoleId;
    public long accountId;
    public double weight;
    public double bmi;
    public double axunge;
    public double bone;
    public double muscle;
    public double water;
    public double metabolism;
    public int bodyAge;
    public double viscera;
    public String weightTime = "";
    public String uploadTime = "";
    public String scaleWeight = "";
    public int scaleProperty;
    public long productId;
    public double r1;
    public int score;
    public double bw;
    public int age;
    public int sex;
    public int height;
    public String rn8;
    public String mtype = "weight";
    public String source = "import";
    public int seq;
    public String deviceMac = "";

    public Measurement copy() {
        Measurement m = new Measurement();
        m.localId = localId;
        m.nativeId = nativeId;
        m.profileId = profileId;
        m.nativeRoleId = nativeRoleId;
        m.accountId = accountId;
        m.weight = weight;
        m.bmi = bmi;
        m.axunge = axunge;
        m.bone = bone;
        m.muscle = muscle;
        m.water = water;
        m.metabolism = metabolism;
        m.bodyAge = bodyAge;
        m.viscera = viscera;
        m.weightTime = weightTime;
        m.uploadTime = uploadTime;
        m.scaleWeight = scaleWeight;
        m.scaleProperty = scaleProperty;
        m.productId = productId;
        m.r1 = r1;
        m.score = score;
        m.bw = bw;
        m.age = age;
        m.sex = sex;
        m.height = height;
        m.rn8 = rn8;
        m.mtype = mtype;
        m.source = source;
        m.seq = seq;
        m.deviceMac = deviceMac;
        return m;
    }
}
