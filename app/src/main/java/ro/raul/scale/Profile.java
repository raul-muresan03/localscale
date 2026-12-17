package ro.raul.scale;

public class Profile {
    public long localId;
    public long nativeId;
    public long accountId;
    public String nickname = "";
    public int heightCm;
    public String birthday = "";
    public String sex = "";
    public String createTime = "";
    public String modifyTime = "";
    public String iconImagePath = "";
    public int currentState;
    public double weightGoal;
    public double weightInit;
    public int roleType;
    public int stepGoal;
    public int isMain;
    public double weightCurrent;

    public Profile copy() {
        Profile p = new Profile();
        p.localId = localId;
        p.nativeId = nativeId;
        p.accountId = accountId;
        p.nickname = nickname;
        p.heightCm = heightCm;
        p.birthday = birthday;
        p.sex = sex;
        p.createTime = createTime;
        p.modifyTime = modifyTime;
        p.iconImagePath = iconImagePath;
        p.currentState = currentState;
        p.weightGoal = weightGoal;
        p.weightInit = weightInit;
        p.roleType = roleType;
        p.stepGoal = stepGoal;
        p.isMain = isMain;
        p.weightCurrent = weightCurrent;
        return p;
    }

    public int sexCode() {
        if (sex == null) return 0;
        String s = sex.trim();
        if (s.equals("1") || s.equalsIgnoreCase("M") || s.equalsIgnoreCase("male") || s.contains("男")) return 1;
        if (s.equals("2") || s.equalsIgnoreCase("F") || s.equalsIgnoreCase("female") || s.contains("女")) return 2;
        return 0;
    }

    @Override
    public String toString() {
        return nickname == null || nickname.isEmpty() ? ("Profil " + localId) : nickname;
    }
}
