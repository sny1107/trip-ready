document.addEventListener('DOMContentLoaded', () => {

    const slides = document.querySelectorAll('.signup-slide');
    const dots = document.querySelectorAll('.signup-dots span');
    const toggle = document.getElementById('signupSlideToggle');

    if (slides.length < 3 || !toggle) return;

    let current = 0;
    let timer = null;

    function updateSlides() {

        slides.forEach((slide) => {
            slide.classList.remove(
                'is-center',
                'is-left',
                'is-right'
            );
        });

        const left =
            (current - 1 + slides.length) % slides.length;

        const right =
            (current + 1) % slides.length;

        slides[current].classList.add('is-center');
        slides[left].classList.add('is-left');
        slides[right].classList.add('is-right');

        dots.forEach((dot, index) => {
            dot.classList.toggle('active', index === current);
        });
    }

    function nextSlide() {
        current = (current + 1) % slides.length;
        updateSlides();
    }

    function startSlides() {
        if (timer !== null) return;
        timer = setInterval(nextSlide, 2000);
        toggle.textContent = '슬라이드 일시정지';
    }

    function stopSlides() {
        clearInterval(timer);
        timer = null;
        toggle.textContent = '슬라이드 재생';
    }

    toggle.addEventListener('click', () => {
        if (timer !== null) {
            stopSlides();
        } else {
            startSlides();
        }
    });

    updateSlides();

    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        stopSlides();
    } else {
        startSlides();
    }
});