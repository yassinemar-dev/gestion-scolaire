document.addEventListener('DOMContentLoaded', function () {
    const profilDemo = document.getElementById('profil-demo');
    const champEmail = document.getElementById('email');

    if (!profilDemo || !champEmail) {
        return;
    }

    profilDemo.addEventListener('change', function () {
        const optionChoisie = profilDemo.options[profilDemo.selectedIndex];
        if (optionChoisie && optionChoisie.dataset.email) {
            champEmail.value = optionChoisie.dataset.email;
        }
    });
});
