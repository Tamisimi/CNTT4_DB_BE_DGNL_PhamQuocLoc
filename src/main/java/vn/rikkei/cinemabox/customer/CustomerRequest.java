package vn.rikkei.cinemabox.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CustomerRequest {

    @NotBlank(message = "fullName không được để trống")
    @Size(max = 100, message = "fullName tối đa 100 ký tự")
    private String fullName;

    @NotBlank(message = "email không được để trống")
    @Email(message = "email không đúng định dạng")
    @Size(max = 150, message = "email tối đa 150 ký tự")
    private String email;

    @Pattern(regexp = "^$|^0\\d{9}$", message = "phone phải gồm 10 chữ số bắt đầu bằng 0")
    private String phone;

    @Pattern(regexp = "STANDARD|GOLD", message = "memberLevel chỉ nhận STANDARD hoặc GOLD")
    private String memberLevel;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getMemberLevel() { return memberLevel; }
    public void setMemberLevel(String memberLevel) { this.memberLevel = memberLevel; }
}