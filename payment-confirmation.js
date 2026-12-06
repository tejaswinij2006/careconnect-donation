
document.addEventListener("DOMContentLoaded", function () {

    const params = new URLSearchParams(window.location.search);

    const amount = Number(params.get("amount"));
    const method = params.get("method");

    if (
        !Number.isSafeInteger(amount) ||
        amount <= 0 ||
        !["UPI", "Net Banking"].includes(method)
    ) {
        alert("Invalid donation details.");
        window.location.replace("donation.html");
        return;
    }

    document.getElementById("confirmationAmount").textContent =
        "₹" + amount.toLocaleString("en-IN");

    document.getElementById("confirmationMethod").textContent =
        "Payment Method: " + method;

    document.getElementById("proceedButton")
        .addEventListener("click", function () {

            const payment = {
                organization: "Saanidhya Senior Living Old Age Home",
                amount: amount,
                method: method,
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
