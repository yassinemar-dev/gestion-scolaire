document.addEventListener('DOMContentLoaded', function () {
    const profilDemo = document.getElementById('profil-demo');
    const champEmail = document.getElementById('email');

    if (profilDemo && champEmail) {
        profilDemo.addEventListener('change', function () {
            const optionChoisie = profilDemo.options[profilDemo.selectedIndex];
            if (optionChoisie && optionChoisie.dataset.email) {
                champEmail.value = optionChoisie.dataset.email;
            }
        });
    }

    document.querySelectorAll('[data-filtre-auto]').forEach(function (filtre) {
        filtre.addEventListener('change', function () {
            if (filtre.form) {
                filtre.form.submit();
            }
        });
    });
});
