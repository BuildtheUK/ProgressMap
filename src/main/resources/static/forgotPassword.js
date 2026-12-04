import {isPasswordValid,initiatePasswordBoxButtons} from "./PasswordUtils.js";

const resetPasswordState = {
    username: "",
    newPassword: ""
};
const usernameInput = document.getElementById("usernameInput")
const usernameForm = document.getElementById("enterUsernameForm")
const passwordInput = document.getElementById("passwordInput")
const repeatPasswordInput = document.getElementById("repeatPasswordInput")
const passwordForm = document.getElementById("enterNewPasswordForm")
const usernameBottomBar = document.getElementById("enterUsernameBottomBar")
const errorMessage = document.getElementById("errorMessage")
const successMessage = document.getElementById("successMessage")
const requestNewOtc = document.getElementById("btnResendCode")
const infoBox = document.getElementById("infoMessage")

initiatePasswordBoxButtons()

passwordForm.style.display = "flex"

passwordForm.addEventListener("submit", (e) => {
    e.preventDefault()

    let errors = []

    if(repeatPasswordInput.value !== null){
        let passwordErrors = isPasswordValid(passwordInput.value)
        if(passwordErrors.length > 0){
            errors.push(...passwordErrors)
            passwordInput.parentElement.classList.add('incorrect')
        }
        if(passwordInput.value !== repeatPasswordInput.value){
            errors.push('Passwords must match')
            passwordInput.parentElement.classList.add('incorrect')
            repeatPasswordInput.parentElement.classList.add('incorrect')
        }
        if (errors.length > 0){
            errorMessage.innerText = errors.join(". ")
        }
        else{

            fetch("/auth/reset-password", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    username: usernameInput.value,
                    newPassword: passwordInput.value,
                })
            }).then(async res => {
                const data = await res.json().catch(() => ({}));
                if (!res.ok) {
                    const serverError = data.errors.join(". ");
                    throw new Error(serverError);
                }
                sessionStorage.setItem("OTC", data.code)
                window.location.replace("verification.html")
            }).catch(err => {console.error(err); errorMessage.innerText = err.message});


        }

    return errors;
}}
)



