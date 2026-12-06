
document.addEventListener("DOMContentLoaded", function () {

    const organization = "Saanidhya Senior Living Old Age Home";

    const websiteURL =
        "https://tejaswinij2006.github.io/careconnect-donation/";

    let donation;

    try {
        donation = JSON.parse(
            localStorage.getItem("careConnectDonation") || "null"
        );
    } catch (error) {
        donation = null;
    }

    const amount = Number(donation?.amount);

    if (!Number.isSafeInteger(amount) || amount <= 0) {
        alert("Please select a valid donation amount first.");
        window.location.replace("donation.html");
        return;
    }

    const paymentAmount = document.getElementById("paymentAmount");
    const qrSection = document.getElementById("qrSection");
    const qrCode = document.getElementById("qrCode");
    const qrAmount = document.getElementById("qrAmount");
    const payButton = document.getElementById("payButton");

    const methods = document.querySelectorAll(
        'input[name="paymentMethod"]'
    );

    paymentAmount.textContent =
        "₹" + amount.toLocaleString("en-IN");

    qrAmount.textContent =
        "₹" + amount.toLocaleString("en-IN");

    function generateQR() {

        qrCode.innerHTML = "";

        if (typeof QRCode === "undefined") {
            qrCode.textContent = "QR library unavailable.";
            return;
        }

        const confirmationURL = new URL(
            "payment-confirmation.html",
            websiteURL
        );

        confirmationURL.searchParams.set("amount", amount);
        confirmationURL.searchParams.set("method", "UPI");

        new QRCode(qrCode, {
            text: confirmationURL.href,
            width: 200,
            height: 200,
            correctLevel: QRCode.CorrectLevel.H
        });
    }

    function updatePaymentMethod() {

        const selected = document.querySelector(
            'input[name="paymentMethod"]:checked'
        );

        if (selected && selected.value === "UPI") {
            qrSection.style.display = "block";
            generateQR();
        } else {
            qrSection.style.display = "none";
        }
    }

    methods.forEach(function (method) {
        method.addEventListener("change", updatePaymentMethod);
    });

    updatePaymentMethod();

    payButton.textContent = "Proceed to Confirmation";

    payButton.addEventListener("click", function () {

        const selected = document.querySelector(
            'input[name="paymentMethod"]:checked'
        );

        if (!selected) {
            alert("Please select a payment method.");
            return;
        }

        window.location.href =
            "payment-confirmation.html?amount=" +
            amount +
            "&method=" +
            encodeURIComponent(selected.value);
    });

});
