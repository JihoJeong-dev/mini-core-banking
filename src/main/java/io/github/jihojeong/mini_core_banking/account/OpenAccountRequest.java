package io.github.jihojeong.mini_core_banking.account;

//계좌 개설 요청
public class OpenAccountRequest {

    private String ownerName;

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }
}
