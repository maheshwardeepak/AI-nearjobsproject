import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { I18nextProvider } from 'react-i18next';
import { MemoryRouter } from 'react-router-dom';
import { Provider } from 'react-redux';

import { HomePage } from '@/pages/HomePage';
import { i18n } from '@/lib/i18n';
import { store } from '@/app/store';

function renderHome() {
  return render(
    <Provider store={store}>
      <I18nextProvider i18n={i18n}>
        <MemoryRouter>
          <HomePage />
        </MemoryRouter>
      </I18nextProvider>
    </Provider>,
  );
}

describe('HomePage', () => {
  it('renders the hero title and both CTAs', () => {
    renderHome();
    expect(screen.getByRole('heading', { level: 1 })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /find jobs near me/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /post a job/i })).toBeInTheDocument();
  });
});
