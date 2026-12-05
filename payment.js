
document.addEventListener("DOMContentLoaded", function () {

    const donation = JSON.parse(
        localStorage.getItem("careConnectDonation") || "null"
    );

    const organization = "Saanidhya Senior Living Old Age Home";

    if (
        !donation ||
        !Number.isSafeInteger(Number(donation.amount)) ||
        Number(donation.amount) <= 0
    ) {
        alert("Please select a donation amount first.");
        window.location.href = "donation.html";
        return;
    }

    const amount = Number(donation.amount);

    // Display donation amount
    document.getElementById("paymentAmount").textContent =
        "₹" + amount.toLocaleString("en-IN");

    const methods = document.querySelectorAll(
        'input[name="paymentMethod"]'
    );

    const qrSection = document.getElementById("qrSection");
    const qrCode = document.getElementById("qrCode");
    const qrAmount = document.getElementById("qrAmount");
    const payButton = document.getElementById("payButton");

    // Generate QR code
    function generateQR() {

        qrCode.innerHTML = "";

        const currentPage = new URL(
            "donation-preview.html",
            window.location.href
        );

        currentPage.searchParams.set("amount", amount);

        if (typeof QRCode === "undefined") {
            qrCode.textContent =
                "QR library unavailable. Please check your internet connection.";
            return;
        }

        new QRCode(qrCode, {
            text: currentPage.href,
            width: 200,
            height: 200,
            correctLevel: QRCode.CorrectLevel.H
        });

        qrAmount.textContent =
            "₹" + amount.toLocaleString("en-IN");
    }

    // Show QR for UPI and hide it for Net Banking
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

    // IMPORTANT: Run once when page loads
    updatePaymentMethod();

    // Demo payment button
    payButton.addEventListener("click", function () {

        const selected = document.querySelector(
            'input[name="paymentMethod"]:checked'
        );

        if (!selected) {
            alert("Please select a payment method.");
            return;
        }

        const payment = {
            organization: organization,
            amount: amount,
            method: selected.value,
            transactionId: "CC-DEMO-" + Date.now(),
            date: new Date().toLocaleString("en-IN"),
            status: "DEMO_SUCCESS"
        };

        localStorage.setItem(
            "careConnectPayment",
            JSON.stringify(payment)
        );

        window.location.href = "payment-success.html";
    });

});
