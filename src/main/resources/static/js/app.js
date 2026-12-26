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

    function normaliserTexte(texte) {
        return texte.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
    }

    document.querySelectorAll('[data-recherche-eleve]').forEach(function (champ) {
        const select = document.querySelector(champ.dataset.rechercheEleve);
        const message = document.getElementById('aucun-eleve-trouve');
        if (!select) {
            return;
        }
        const options = Array.from(select.options).filter(function (option) {
            return option.value !== '';
        });

        champ.addEventListener('input', function () {
            const terme = normaliserTexte(champ.value.trim());
            let visibles = 0;
            options.forEach(function (option) {
                const correspond = terme === '' || normaliserTexte(option.textContent).includes(terme);
                option.hidden = !correspond;
                option.disabled = !correspond;
                if (correspond) {
                    visibles++;
                }
            });
            if (select.selectedOptions.length > 0 && select.selectedOptions[0].disabled) {
                select.value = '';
            }
            if (message) {
                message.hidden = !(terme !== '' && visibles === 0 && options.length > 0);
            }
        });
    });

    document.querySelectorAll('[data-recharge-annee]').forEach(function (annee) {
        annee.addEventListener('change', function () {
            const url = new URL(window.location.href);
            url.pathname = '/admin/inscriptions';
            url.search = annee.value ? '?annee=' + encodeURIComponent(annee.value) : '';
            window.location.assign(url.toString());
        });
    });
});
