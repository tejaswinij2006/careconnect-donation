
// CareConnect - Donation Page JavaScript

document.addEventListener("DOMContentLoaded", function () {

    const amountButtons = document.querySelectorAll(".amount-btn");
    const customAmount = document.getElementById("customAmount");
    const selectedAmount = document.getElementById("selectedAmount");
    const donationForm = document.getElementById("donationForm");

    let donationValue = 0;

    // Select a preset donation amount
    amountButtons.forEach(function (button) {

        button.addEventListener("click", function () {

            amountButtons.forEach(function (btn) {
                btn.classList.remove("active");
            });

            button.classList.add("active");

            donationValue = Number(button.dataset.amount);

            customAmount.value = "";

            selectedAmount.textContent =
                "₹" + donationValue.toLocaleString("en-IN");

        });

    });

    // Enter custom donation amount
    customAmount.addEventListener("input", function () {

        amountButtons.forEach(function (button) {
            button.classList.remove("active");
        });

        donationValue = Number(customAmount.value);

        if (
            customAmount.value.trim() === "" ||
            donationValue <= 0 ||
            !Number.isSafeInteger(donationValue)
        ) {
            donationValue = 0;
            selectedAmount.textContent = "₹0";
            return;
        }

        selectedAmount.textContent =
            "₹" + donationValue.toLocaleString("en-IN");

    });

    // Proceed to payment page
    donationForm.addEventListener("submit", function (event) {

        event.preventDefault();

        if (
            donationValue <= 0 ||
            !Number.isSafeInteger(donationValue)
        ) {
            alert("Please select or enter a valid donation amount.");
            return;
        }

        // Store only the donation amount
        const donationDetails = {
            amount: donationValue,
            organization: "Saanidhya Senior Living Old Age Home"
        };

        localStorage.setItem(
            "careConnectDonation",
            JSON.stringify(donationDetails)
        );

        // Move to payment page
        window.location.href = "payment.html";

    });

});
