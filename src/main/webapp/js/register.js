(function () {
    var form = document.getElementById('registerForm');
    var userId = document.getElementById('userId');
    var password = document.getElementById('password');
    var role = document.getElementById('role');
    var message = document.getElementById('message');
    var button = document.getElementById('registerBtn');

    function show(text) {
        message.textContent = text;
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        show('');
        if (!userId.value.trim() || !password.value) {
            show('用户ID和密码都要填');
            return;
        }

        button.disabled = true;
        button.textContent = '注册中...';
        var result = await apiPost('api/register', {
            userId: userId.value.trim(),
            password: password.value,
            role: role.value
        });
        button.disabled = false;
        button.textContent = '注册';

        if (result.body.code === 'SUCCESS') {
            alert('注册成功 请登录');
            location.replace('index.html');
            return;
        }
        show(result.body.message || '注册失败 请重试');
    });
})();
