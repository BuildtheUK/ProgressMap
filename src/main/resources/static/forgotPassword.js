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

passwordForm.style.display = "none"

usernameForm.addEventListener("submit" , (e) => {
    e.preventDefault()
    let errors = []
        resetPasswordState.username = usernameInput.value
        passwordForm.style.display = "flex"
        usernameBottomBar.display = "flex"
        infoBox.innerText = "Please enter a new password"
} )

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
                    username: resetPasswordState.username,
                    newPassword: passwordInput.value,
                })
            }).then(res => {
                if (!res.ok){
                    throw new Error("Unable to reset password")
                }
                //display confirmation popup
                //needs to show a message of GO ONTO THE SERVER
                window.location.replace("login.html")
            }).catch(err => {console.error(err); errorMessage.innerText = "Unable to reset password"});


        }

    return errors;
}}
)



