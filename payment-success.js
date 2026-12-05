
// CareConnect - Payment Confirmation JavaScript

document.addEventListener("DOMContentLoaded", function () {

    const savedPayment =
        localStorage.getItem("careConnectPayment");

    if (!savedPayment) {
        alert("No demo payment record found. Please start again.");
        window.location.replace("donation.html");
        return;
    }

    let payment;

    try {
        payment = JSON.parse(savedPayment);
    } catch (error) {
        alert("Invalid payment record. Please start again.");
        window.location.replace("donation.html");
        return;
    }

    const organization =
        "Saanidhya Senior Living Old Age Home";

    // Validate payment information
    if (
        !payment ||
        payment.status !== "DEMO_SUCCESS" ||
        payment.organization !== organization ||
        !Number.isSafeInteger(payment.amount) ||
        payment.amount <= 0 ||
        !["UPI", "Net Banking"].includes(payment.method) ||
        typeof payment.transactionId !== "string" ||
        typeof payment.date !== "string"
    ) {
        alert("Invalid demo payment record.");
        window.location.replace("donation.html");
        return;
    }

    // Display receipt information
    document.getElementById("receiptOrganization").textContent =
        payment.organization;

    document.getElementById("receiptAmount").textContent =
        "₹" + payment.amount.toLocaleString("en-IN");

    document.getElementById("receiptMethod").textContent =
        payment.method;

    document.getElementById("receiptTransaction").textContent =
        payment.transactionId;

    document.getElementById("receiptDate").textContent =
        payment.date;

});
