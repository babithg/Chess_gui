// ============================================================
// Joyful Celebration - Confetti, Ribbons, Stars, Sparkles
// ============================================================

let celebrationInterval = null;
let celebrationTimeout = null;

const CONFETTI_COLORS = [
    '#FFC53D', '#F2637E', '#3BB58A', '#7D90CF', '#F4E4BC',
    '#FF9F43', '#9B7FE6', '#4CC3E0', '#FFFFFF', '#1F2A44'
];

const SHAPES = ['confetti', 'ribbon', 'star', 'sparkle', 'circle'];

function createParticle(container, rect) {
    const el = document.createElement('div');
    const shape = SHAPES[Math.floor(Math.random() * SHAPES.length)];
    const color = CONFETTI_COLORS[Math.floor(Math.random() * CONFETTI_COLORS.length)];
    const size = 6 + Math.random() * 10;
    const startX = Math.random() * rect.width;
    const startY = -20 - Math.random() * 40;
    const endX = startX + (Math.random() - 0.5) * 180;
    const duration = 2.5 + Math.random() * 2;
    const delay = Math.random() * 0.3;
    const rotation = Math.random() * 720 - 360;
    const wobble = 30 + Math.random() * 60;

    el.className = 'celebrate-particle';
    el.style.left = startX + 'px';
    el.style.top = startY + 'px';
    el.style.animationDuration = duration + 's';
    el.style.animationDelay = delay + 's';
    el.style.setProperty('--end-x', (endX - startX) + 'px');
    el.style.setProperty('--rotation', rotation + 'deg');
    el.style.setProperty('--wobble', wobble + 'px');

    if (shape === 'confetti') {
        el.style.width = size + 'px';
        el.style.height = size * 0.6 + 'px';
        el.style.background = color;
        el.style.borderRadius = '2px';
    } else if (shape === 'ribbon') {
        el.style.width = size * 0.35 + 'px';
        el.style.height = size * 2.5 + 'px';
        el.style.background = `linear-gradient(180deg, ${color}, ${color}88)`;
        el.style.borderRadius = '2px';
    } else if (shape === 'star') {
        el.style.width = size * 1.2 + 'px';
        el.style.height = size * 1.2 + 'px';
        el.style.background = 'none';
        el.textContent = '★';
        el.style.fontSize = size * 1.2 + 'px';
        el.style.color = color;
        el.style.lineHeight = '1';
        el.style.textShadow = `0 0 4px ${color}`;
    } else if (shape === 'sparkle') {
        el.style.width = size * 0.8 + 'px';
        el.style.height = size * 0.8 + 'px';
        el.style.background = 'none';
        el.textContent = '✦';
        el.style.fontSize = size + 'px';
        el.style.color = color;
        el.style.lineHeight = '1';
        el.style.textShadow = `0 0 6px ${color}, 0 0 12px ${color}55`;
    } else {
        el.style.width = size * 0.7 + 'px';
        el.style.height = size * 0.7 + 'px';
        el.style.background = color;
        el.style.borderRadius = '50%';
        el.style.boxShadow = `0 0 4px ${color}88`;
    }

    container.appendChild(el);

    // Remove after animation
    setTimeout(() => {
        if (el.parentNode) el.parentNode.removeChild(el);
    }, (duration + delay) * 1000 + 100);
}

function createBurstRing(container, rect) {
    // Create a burst of particles from the center
    const cx = rect.width / 2;
    const cy = rect.height / 2;
    const count = 12 + Math.floor(Math.random() * 8);

    for (let i = 0; i < count; i++) {
        const el = document.createElement('div');
        const color = CONFETTI_COLORS[Math.floor(Math.random() * CONFETTI_COLORS.length)];
        const angle = (i / count) * Math.PI * 2;
        const dist = 80 + Math.random() * 120;
        const size = 5 + Math.random() * 6;
        const endX = Math.cos(angle) * dist;
        const endY = Math.sin(angle) * dist;

        el.className = 'celebrate-burst';
        el.style.left = cx + 'px';
        el.style.top = cy + 'px';
        el.style.width = size + 'px';
        el.style.height = size + 'px';
        el.style.background = color;
        el.style.borderRadius = '50%';
        el.style.boxShadow = `0 0 8px ${color}`;
        el.style.setProperty('--burst-x', endX + 'px');
        el.style.setProperty('--burst-y', endY + 'px');
        el.style.animationDelay = (Math.random() * 0.15) + 's';

        container.appendChild(el);
        setTimeout(() => {
            if (el.parentNode) el.parentNode.removeChild(el);
        }, 1200);
    }
}

function createSideStreamers(container, rect) {
    // Streamers from left and right edges
    for (let i = 0; i < 6; i++) {
        const el = document.createElement('div');
        const color = CONFETTI_COLORS[Math.floor(Math.random() * CONFETTI_COLORS.length)];
        const fromLeft = Math.random() < 0.5;
        const y = rect.height * 0.1 + Math.random() * rect.height * 0.5;

        el.className = 'celebrate-streamer';
        el.style.top = y + 'px';
        el.style.left = fromLeft ? '-10px' : '';
        el.style.right = fromLeft ? '' : '-10px';
        el.style.width = '4px';
        el.style.height = (30 + Math.random() * 50) + 'px';
        el.style.background = `linear-gradient(${fromLeft ? '90deg' : '270deg'}, ${color}, transparent)`;
        el.style.borderRadius = '2px';
        el.style.setProperty('--streamer-dir', fromLeft ? '1' : '-1');
        el.style.animationDelay = (i * 0.15) + 's';

        container.appendChild(el);
        setTimeout(() => {
            if (el.parentNode) el.parentNode.removeChild(el);
        }, 2500);
    }
}

function startCelebration(isVictory) {
    stopCelebration();

    const container = document.getElementById('celebration');
    if (!container) return;
    container.innerHTML = '';

    const board = document.getElementById('board');
    const rect = board.getBoundingClientRect();
    const contRect = container.getBoundingClientRect();

    // Initial big burst from center
    createBurstRing(container, { width: contRect.width, height: contRect.height });

    // Side streamers
    setTimeout(() => createSideStreamers(container, { width: contRect.width, height: contRect.height }), 200);

    // Continuous confetti rain
    let waveCount = 0;
    const maxWaves = isVictory ? 25 : 10;

    function spawnWave() {
        if (waveCount >= maxWaves) return;
        const r = { width: contRect.width, height: contRect.height };
        const count = isVictory ? (8 + Math.floor(Math.random() * 6)) : 4;
        for (let i = 0; i < count; i++) {
            createParticle(container, r);
        }
        waveCount++;

        // Extra bursts for victory
        if (isVictory && waveCount % 5 === 0) {
            createBurstRing(container, r);
        }
    }

    // First wave immediately
    spawnWave();

    // Then continuous waves
    celebrationInterval = setInterval(spawnWave, isVictory ? 350 : 600);

    // Stop after a while
    celebrationTimeout = setTimeout(() => {
        if (celebrationInterval) { clearInterval(celebrationInterval); celebrationInterval = null; }
    }, isVictory ? 9000 : 6000);
}

function stopCelebration() {
    if (celebrationInterval) { clearInterval(celebrationInterval); celebrationInterval = null; }
    if (celebrationTimeout) { clearTimeout(celebrationTimeout); celebrationTimeout = null; }
    const container = document.getElementById('celebration');
    if (container) container.innerHTML = '';
}

