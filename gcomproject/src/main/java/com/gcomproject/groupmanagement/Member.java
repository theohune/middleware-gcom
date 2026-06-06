package com.gcomproject.groupmanagement;

public class Member {
    private String username;
    private String ip;

    public Member(String username, String ip){
        this.username = username;
        this.ip = ip;
    }

    public String getIp()  { return this.ip; }
    public String getUsername() { return username; }

    public void setUsername(String username) { this.username = username; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Member m)) return false;
        return m.getUsername().equals(getUsername()) && m.getIp().equals(getIp());
    }
}
